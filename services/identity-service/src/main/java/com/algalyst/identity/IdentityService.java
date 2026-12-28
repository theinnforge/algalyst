package com.algalyst.identity;

import com.algalyst.audit.History;
import com.algalyst.audit.SafeSnapshot;
import com.algalyst.foundation.ActorContext;
import com.algalyst.foundation.Scope;
import com.algalyst.identity.AuthData.Challenge;
import com.algalyst.identity.AuthData.Channel;
import com.algalyst.identity.AuthData.Client;
import com.algalyst.identity.AuthData.Grant;
import com.algalyst.identity.AuthData.Principal;
import com.algalyst.identity.AuthData.Profile;
import com.algalyst.identity.AuthData.Purpose;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class IdentityService {
  private record Result<T>(T value, AuthFailure failure) {
    static <T> Result<T> ok(T value) {
      return new Result<>(value, null);
    }

    static <T> Result<T> denied(AuthFailure failure) {
      return new Result<>(null, failure);
    }

    T require() {
      if (failure != null) {
        throw failure;
      }
      return value;
    }
  }

  private record Pending(
      UUID id,
      String phone,
      Purpose purpose,
      UUID user,
      UUID session,
      String codeHash,
      int attempts,
      String delivery,
      OffsetDateTime expires,
      OffsetDateTime consumed) {}

  private final JdbcTemplate jdbc;
  private final Clock clock;
  private final AuthSecrets secrets;
  private final OtpDelivery delivery;
  private final AuthRateLimits limits;
  private final Sessions sessions;
  private final History history;
  private final TransactionTemplate transactions;

  public IdentityService(
      JdbcTemplate jdbc,
      Clock clock,
      AuthSecrets secrets,
      OtpDelivery delivery,
      AuthRateLimits limits,
      Sessions sessions,
      History history,
      PlatformTransactionManager manager) {
    this.jdbc = jdbc;
    this.clock = clock;
    this.secrets = secrets;
    this.delivery = delivery;
    this.limits = limits;
    this.sessions = sessions;
    this.history = history;
    transactions = new TransactionTemplate(manager);
  }

  public Challenge request(String input, Channel channel, Client client, Principal principal) {
    String phone = PhoneNumber.normalize(input);
    Purpose purpose = principal == null ? Purpose.LOGIN : Purpose.PHONE_CHANGE;
    if (principal != null
        && clock.millis() - principal.authenticatedAt() >= Duration.ofMinutes(15).toMillis()) {
      throw AuthFailure.recentLogin();
    }
    Result<Challenge> result =
        Objects.requireNonNull(
            transactions.execute(status -> {
              lockPhone(phone);
              List<OffsetDateTime> recent =
                  jdbc.queryForList(
                      "SELECT created_at FROM otp_challenges WHERE phone = ? ORDER BY created_at DESC LIMIT 1",
                      OffsetDateTime.class,
                      phone);
              if (!recent.isEmpty() && recent.getFirst().plusSeconds(60).isAfter(now())) {
                long remaining =
                    Duration.between(now(), recent.getFirst().plusSeconds(60)).toMillis();
                return Result.denied(AuthFailure.cooldown(Math.max(1, (remaining + 999) / 1000)));
              }
              AuthRateLimits.Decision limit = limits.check("request", phone, client, 5, 20, 10);
              if (!limit.allowed()) {
                return Result.denied(
                    AuthFailure.limited(limits.retryAfterSeconds(), limit.phoneOnly()));
              }
              UUID id = UUID.randomUUID();
              String code = secrets.otp();
              boolean sent = true;
              try {
                delivery.send(phone, code, channel);
              } catch (OtpDelivery.Unavailable failure) {
                sent = false;
              }
              // Invalidate older challenges only after locking the phone, the same order used by
              // verification.
              jdbc.update(
                  "UPDATE otp_challenges SET consumed_at = ? WHERE phone = ? AND consumed_at IS NULL",
                  now(),
                  phone);
              jdbc.update(
                  """
                  INSERT INTO otp_challenges
                    (id, phone, purpose, requester_user_id, requester_session_id, code_hash,
                     delivery_state, channel, created_at, expires_at)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                  """,
                  id,
                  phone,
                  purpose.name(),
                  principal == null ? null : principal.userId(),
                  principal == null ? null : principal.sessionId(),
                  secrets.keyed(id + ":" + code),
                  sent ? "SENT" : "FAILED",
                  channel.name(),
                  now(),
                  now().plusMinutes(5));
              if (!sent) {
                return Result.denied(AuthFailure.unavailable());
              }
              return Result.ok(
                  new Challenge(
                      id,
                      now().plusMinutes(5).toInstant().toEpochMilli(),
                      now().plusSeconds(60).toInstant().toEpochMilli()));
            }));
    return result.require();
  }

  public Grant verify(UUID id, String code, Client client, Principal principal) {
    Result<Grant> result =
        Objects.requireNonNull(
            transactions.execute(status -> {
              List<String> phones =
                  jdbc.queryForList(
                      "SELECT phone FROM otp_challenges WHERE id = ?", String.class, id);
              String phone = phones.isEmpty() ? null : phones.getFirst();
              if (phone != null) {
                lockPhone(phone);
              }
              AuthRateLimits.Decision limit = limits.check("verify", phone, client, 30, 100, 50);
              if (!limit.allowed()) {
                return Result.denied(
                    AuthFailure.limited(limits.retryAfterSeconds(), limit.phoneOnly()));
              }
              Pending pending = pending(id);
              Purpose purpose = principal == null ? Purpose.LOGIN : Purpose.PHONE_CHANGE;
              if (pending == null
                  || pending.purpose() != purpose
                  || pending.consumed() != null
                  || !pending.expires().isAfter(now())
                  || pending.attempts() >= 5
                  || !pending.delivery().equals("SENT")
                  || (principal != null
                      && (!principal.userId().equals(pending.user())
                          || !principal.sessionId().equals(pending.session())))) {
                return Result.denied(AuthFailure.invalidCode());
              }
              if (code == null
                  || !code.matches("[0-9]{6}")
                  || !secrets.matches(pending.codeHash(), id + ":" + code)) {
                jdbc.update("UPDATE otp_challenges SET attempts = attempts + 1 WHERE id = ?", id);
                return Result.denied(AuthFailure.invalidCode());
              }
              jdbc.update("UPDATE otp_challenges SET consumed_at = ? WHERE id = ?", now(), id);
              if (principal == null) {
                return Result.ok(login(phone, client.requestId()));
              }
              if (clock.millis() - principal.authenticatedAt()
                  >= Duration.ofMinutes(15).toMillis()) {
                return Result.denied(AuthFailure.recentLogin());
              }
              List<UUID> current =
                  jdbc.queryForList(
                      "SELECT id FROM users WHERE id = ? AND status = 'ACTIVE' FOR UPDATE",
                      UUID.class,
                      principal.userId());
              if (current.isEmpty()) {
                return Result.denied(AuthFailure.unauthorized());
              }
              sessions.requireActive(principal);
              List<UUID> owners =
                  jdbc.queryForList("SELECT id FROM users WHERE phone = ?", UUID.class, phone);
              if (!owners.isEmpty() && !owners.getFirst().equals(principal.userId())) {
                return Result.denied(AuthFailure.phoneConflict());
              }
              jdbc.update(
                  "UPDATE users SET phone = ?, version = version + 1, updated_at = ? WHERE id = ?",
                  phone,
                  now(),
                  principal.userId());
              Profile profile = sessions.profile(principal.userId());
              history.append(
                  new ActorContext(Scope.global(), profile.id(), client.requestId()),
                  new History.Change(
                      "user",
                      profile.id(),
                      profile.version(),
                      History.Action.UPDATE,
                      SafeSnapshot.redacted(),
                      SafeSnapshot.lifecycle(profile.version(), false)));
              sessions.revokeAll(profile.id(), client.requestId());
              return Result.ok(sessions.create(profile, client.requestId()));
            }));
    // Failed attempts and refresh-replay revocations must commit before returning public errors.
    return result.require();
  }

  private Grant login(String phone, String requestId) {
    List<Profile> existing =
        jdbc.query(
            "SELECT id, phone, version FROM users WHERE phone = ? FOR UPDATE",
            (rs, row) -> new Profile(rs.getObject(1, UUID.class), rs.getString(2), rs.getLong(3)),
            phone);
    Profile profile;
    if (existing.isEmpty()) {
      UUID id = UUID.randomUUID();
      jdbc.update(
          "INSERT INTO users (id, phone, created_at, updated_at) VALUES (?, ?, ?, ?)",
          id,
          phone,
          now(),
          now());
      profile = new Profile(id, phone, 0);
      history.append(
          new ActorContext(Scope.global(), id, requestId),
          new History.Change(
              "user",
              id,
              0,
              History.Action.CREATE,
              SafeSnapshot.redacted(),
              SafeSnapshot.lifecycle(0, false)));
    } else {
      profile = sessions.profile(existing.getFirst().id());
    }
    return sessions.create(profile, requestId);
  }

  private Pending pending(UUID id) {
    List<Pending> rows =
        jdbc.query(
            """
            SELECT id, phone, purpose, requester_user_id, requester_session_id, code_hash,
                   attempts, delivery_state, expires_at, consumed_at
            FROM otp_challenges WHERE id = ? FOR UPDATE
            """,
            (rs, row) ->
                new Pending(
                    rs.getObject(1, UUID.class),
                    rs.getString(2),
                    Purpose.valueOf(rs.getString(3)),
                    rs.getObject(4, UUID.class),
                    rs.getObject(5, UUID.class),
                    rs.getString(6),
                    rs.getInt(7),
                    rs.getString(8),
                    rs.getObject(9, OffsetDateTime.class),
                    rs.getObject(10, OffsetDateTime.class)),
            id);
    return rows.isEmpty() ? null : rows.getFirst();
  }

  private void lockPhone(String phone) {
    jdbc.query("SELECT pg_advisory_xact_lock(?)", rs -> {}, secrets.lockKey(phone));
  }

  @Scheduled(fixedDelayString = "${algalyst.auth.cleanup-delay:PT15M}")
  public void cleanup() {
    transactions.executeWithoutResult(status -> {
      OffsetDateTime cutoff = now().minusDays(1);
      jdbc.update(
          """
          DELETE FROM otp_challenges WHERE id IN
          (SELECT id FROM otp_challenges WHERE expires_at <= ? OR consumed_at <= ?
           ORDER BY id LIMIT 500 FOR UPDATE SKIP LOCKED)
          """,
          cutoff,
          cutoff);
      jdbc.update(
          """
          DELETE FROM sessions WHERE id IN
          (SELECT id FROM sessions WHERE expires_at <= ? OR revoked_at <= ?
           ORDER BY id LIMIT 500 FOR UPDATE SKIP LOCKED)
          """,
          cutoff,
          cutoff);
      jdbc.update(
          """
          DELETE FROM auth_rate_limits WHERE key_hash IN
          (SELECT key_hash FROM auth_rate_limits WHERE expires_at <= ?
           ORDER BY key_hash LIMIT 500 FOR UPDATE SKIP LOCKED)
          """,
          now());
    });
  }

  private OffsetDateTime now() {
    return clock.instant().atOffset(ZoneOffset.UTC);
  }
}
