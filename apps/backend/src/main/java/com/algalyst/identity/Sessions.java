package com.algalyst.identity;

import com.algalyst.audit.History;
import com.algalyst.audit.SafeSnapshot;
import com.algalyst.foundation.ActorContext;
import com.algalyst.foundation.Scope;
import com.algalyst.foundation.api.ApiFailure;
import com.algalyst.foundation.api.PageRequest;
import com.algalyst.foundation.api.PageResult;
import com.algalyst.identity.AuthData.Client;
import com.algalyst.identity.AuthData.Grant;
import com.algalyst.identity.AuthData.Principal;
import com.algalyst.identity.AuthData.Profile;
import com.algalyst.identity.AuthData.SessionView;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Sessions {
  public static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
  public static final Duration SESSION_LIFETIME = Duration.ofDays(30);

  private record Row(
      UUID id, UUID userId, long version, OffsetDateTime expiresAt, OffsetDateTime revokedAt) {}

  private record Renewal(Grant grant, AuthFailure failure) {}

  private final JdbcTemplate jdbc;
  private final History history;
  private final Clock clock;
  private final AuthSecrets secrets;
  private final AuthRateLimits limits;
  private final TransactionTemplate transactions;
  private final TransactionTemplate reads;

  public Sessions(
      JdbcTemplate jdbc,
      History history,
      Clock clock,
      AuthSecrets secrets,
      AuthRateLimits limits,
      PlatformTransactionManager manager) {
    this.jdbc = jdbc;
    this.history = history;
    this.clock = clock;
    this.secrets = secrets;
    this.limits = limits;
    transactions = new TransactionTemplate(manager);
    reads = new TransactionTemplate(manager);
    reads.setReadOnly(true);
    reads.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
  }

  public Principal authenticate(String token) {
    if (!AuthSecrets.validToken(token)) {
      return null;
    }
    List<Principal> rows =
        jdbc.query(
            """
            SELECT s.user_id, s.id, s.created_at FROM sessions s JOIN users u ON u.id = s.user_id
            WHERE s.token_hash = ? AND s.revoked_at IS NULL AND u.status = 'ACTIVE'
              AND s.access_expires_at > ? AND s.expires_at > ?
            """,
            (rs, row) ->
                new Principal(
                    rs.getObject(1, UUID.class),
                    rs.getObject(2, UUID.class),
                    rs.getObject(3, OffsetDateTime.class).toInstant().toEpochMilli()),
            AuthSecrets.hash(token),
            now(),
            now());
    return rows.isEmpty() ? null : rows.getFirst();
  }

  public Profile profile(UUID userId) {
    List<Profile> rows =
        jdbc.query(
            "SELECT id, phone, version FROM users WHERE id = ? AND status = 'ACTIVE'",
            (rs, row) -> new Profile(rs.getObject(1, UUID.class), rs.getString(2), rs.getLong(3)),
            userId);
    if (rows.isEmpty()) {
      throw AuthFailure.unauthorized();
    }
    return rows.getFirst();
  }

  /** Internal operation; the verified-OTP transaction owns both account and session creation. */
  public Grant create(Profile profile, String requestId) {
    requireTransaction();
    UUID id = UUID.randomUUID();
    String token = secrets.token();
    String refresh = secrets.token();
    OffsetDateTime expires = now().plus(SESSION_LIFETIME);
    OffsetDateTime access = now().plus(ACCESS_LIFETIME);
    jdbc.update(
        """
        INSERT INTO sessions (id, user_id, token_hash, access_expires_at, expires_at, created_at, last_used_at)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        id,
        profile.id(),
        AuthSecrets.hash(token),
        access,
        expires,
        now(),
        now());
    jdbc.update(
        "INSERT INTO session_refresh_tokens VALUES (?, ?, ?, NULL)",
        AuthSecrets.hash(refresh),
        id,
        expires);
    audit(profile.id(), id, 0, History.Action.CREATE, requestId);
    return grant(profile, token, refresh, access, expires);
  }

  public Grant refresh(String token, Client client) {
    Renewal result =
        Objects.requireNonNull(
            transactions.execute(status -> {
              if (!limits.allow("refresh", null, client, 0, 100, 50)
                  || !AuthSecrets.validToken(token)) {
                return new Renewal(null, AuthFailure.unauthorized());
              }
              String hash = AuthSecrets.hash(token);
              List<UUID> ids =
                  jdbc.queryForList(
                      "SELECT session_id FROM session_refresh_tokens WHERE token_hash = ? AND expires_at > ?",
                      UUID.class,
                      hash,
                      now());
              if (ids.isEmpty()) {
                return new Renewal(null, AuthFailure.unauthorized());
              }
              Row session = lock(ids.getFirst(), null);
              if (session == null
                  || session.revokedAt() != null
                  || !session.expiresAt().isAfter(now())) {
                return new Renewal(null, AuthFailure.unauthorized());
              }
              // Read token state after acquiring the session lock, not from an earlier join
              // snapshot.
              List<Boolean> used =
                  jdbc.queryForList(
                      "SELECT used_at IS NOT NULL FROM session_refresh_tokens WHERE token_hash = ?",
                      Boolean.class,
                      hash);
              if (used.isEmpty() || used.getFirst()) {
                revoke(session, client.requestId());
                return new Renewal(null, AuthFailure.unauthorized());
              }
              Profile profile = profile(session.userId());
              String accessToken = secrets.token();
              String refreshToken = secrets.token();
              OffsetDateTime access = now().plus(ACCESS_LIFETIME);
              if (access.isAfter(session.expiresAt())) {
                access = session.expiresAt();
              }
              jdbc.update(
                  "UPDATE session_refresh_tokens SET used_at = ? WHERE token_hash = ?",
                  now(),
                  hash);
              jdbc.update(
                  "INSERT INTO session_refresh_tokens VALUES (?, ?, ?, NULL)",
                  AuthSecrets.hash(refreshToken),
                  session.id(),
                  session.expiresAt());
              jdbc.update(
                  "UPDATE sessions SET token_hash = ?, access_expires_at = ?, last_used_at = ?, version = version + 1 WHERE id = ?",
                  AuthSecrets.hash(accessToken),
                  access,
                  now(),
                  session.id());
              audit(
                  session.userId(),
                  session.id(),
                  session.version() + 1,
                  History.Action.UPDATE,
                  client.requestId());
              return new Renewal(
                  grant(profile, accessToken, refreshToken, access, session.expiresAt()), null);
            }));
    if (result.failure() != null) {
      throw result.failure();
    }
    return result.grant();
  }

  public PageResult<SessionView> list(Principal principal, PageRequest page) {
    return Objects.requireNonNull(
        reads.execute(status -> {
          long total =
              jdbc.queryForObject(
                  "SELECT count(*) FROM sessions WHERE user_id = ? AND revoked_at IS NULL AND expires_at > ?",
                  Long.class,
                  principal.userId(),
                  now());
          List<SessionView> rows =
              jdbc.query(
                  """
                  SELECT id, created_at, last_used_at, expires_at FROM sessions
                  WHERE user_id = ? AND revoked_at IS NULL AND expires_at > ?
                  ORDER BY created_at DESC, id LIMIT ? OFFSET ?
                  """,
                  (rs, row) ->
                      new SessionView(
                          rs.getObject(1, UUID.class),
                          principal.sessionId().equals(rs.getObject(1, UUID.class)),
                          rs.getObject(2, OffsetDateTime.class).toInstant().toEpochMilli(),
                          rs.getObject(3, OffsetDateTime.class).toInstant().toEpochMilli(),
                          rs.getObject(4, OffsetDateTime.class).toInstant().toEpochMilli()),
                  principal.userId(),
                  now(),
                  page.size(),
                  page.offset());
          return new PageResult<>(rows, page.page(), page.size(), total);
        }));
  }

  public void revoke(Principal principal, UUID id, String requestId) {
    transactions.executeWithoutResult(status -> {
      Row row = lock(id, principal.userId());
      if (row == null) {
        throw ApiFailure.notFound();
      }
      if (row.revokedAt() == null) {
        revoke(row, requestId);
      }
    });
  }

  public void revokeAll(UUID userId, String requestId) {
    requireTransaction();
    for (UUID id :
        jdbc.queryForList(
            "SELECT id FROM sessions WHERE user_id = ? AND revoked_at IS NULL ORDER BY id",
            UUID.class,
            userId)) {
      Row row = lock(id, userId);
      if (row != null && row.revokedAt() == null) {
        revoke(row, requestId);
      }
    }
  }

  public void requireActive(Principal principal) {
    requireTransaction();
    Row row = lock(principal.sessionId(), principal.userId());
    if (row == null || row.revokedAt() != null || !row.expiresAt().isAfter(now())) {
      throw AuthFailure.unauthorized();
    }
  }

  private Row lock(UUID id, UUID owner) {
    List<Row> rows =
        jdbc.query(
            """
            SELECT id, user_id, version, expires_at, revoked_at FROM sessions
            WHERE id = ? AND (?::uuid IS NULL OR user_id = ?) FOR UPDATE
            """,
            (rs, row) ->
                new Row(
                    rs.getObject(1, UUID.class),
                    rs.getObject(2, UUID.class),
                    rs.getLong(3),
                    rs.getObject(4, OffsetDateTime.class),
                    rs.getObject(5, OffsetDateTime.class)),
            id,
            owner,
            owner);
    return rows.isEmpty() ? null : rows.getFirst();
  }

  private void revoke(Row row, String requestId) {
    jdbc.update(
        "UPDATE sessions SET revoked_at = ?, version = version + 1 WHERE id = ?", now(), row.id());
    audit(row.userId(), row.id(), row.version() + 1, History.Action.UPDATE, requestId);
  }

  private void audit(
      UUID user, UUID session, long version, History.Action action, String requestId) {
    history.append(
        new ActorContext(Scope.global(), user, requestId),
        new History.Change(
            "session",
            session,
            version,
            action,
            SafeSnapshot.redacted(),
            SafeSnapshot.lifecycle(version, false)));
  }

  private Grant grant(
      Profile profile, String token, String refresh, OffsetDateTime access, OffsetDateTime expiry) {
    return new Grant(
        profile,
        token,
        refresh,
        access.toInstant().toEpochMilli(),
        expiry.toInstant().toEpochMilli());
  }

  private void requireTransaction() {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("Session mutations require a transaction");
    }
  }

  private OffsetDateTime now() {
    return clock.instant().atOffset(ZoneOffset.UTC);
  }
}
