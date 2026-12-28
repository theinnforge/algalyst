package com.algalyst.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.algalyst.audit.History;
import com.algalyst.foundation.api.ApiFailure;
import com.algalyst.foundation.api.PageRequest;
import com.algalyst.identity.AuthData.Challenge;
import com.algalyst.identity.AuthData.Channel;
import com.algalyst.identity.AuthData.Client;
import com.algalyst.identity.AuthData.Grant;
import com.algalyst.identity.AuthData.Principal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class IdentityDatabaseTest {
  static final byte[] TEST_SECRET =
      "synthetic-p04-authentication-test-secret".getBytes(StandardCharsets.UTF_8);
  private final MutableClock clock = new MutableClock();
  private final Client client = new Client("127.0.0.1", "synthetic-browser", "auth-test");
  private final String phone = "+12025550123";
  private String schema;
  private JdbcTemplate owner;
  private JdbcTemplate jdbc;
  private IdentityService identity;
  private Sessions sessions;
  private boolean failDelivery;
  private Channel delivered;

  @BeforeEach
  void prepare() {
    schema = "p04_test_" + UUID.randomUUID().toString().replace("-", "");
    owner = new JdbcTemplate(source("algalyst_migrator", "synthetic-local-migrator"));
    migrations("2");
    migrations(null);
    jdbc = new JdbcTemplate(source("algalyst_app", "synthetic-local-app"));
    var manager = new DataSourceTransactionManager(jdbc.getDataSource());
    var secrets = new AuthSecrets(TEST_SECRET, true);
    var history = new History(jdbc, clock);
    var limits = new AuthRateLimits(jdbc, secrets, clock);
    sessions = new Sessions(jdbc, history, clock, secrets, limits, manager);
    identity =
        new IdentityService(
            jdbc,
            clock,
            secrets,
            (number, code, channel) -> {
              delivered = channel;
              if (failDelivery) {
                throw new OtpDelivery.Unavailable();
              }
            },
            limits,
            sessions,
            history,
            manager);
  }

  private DriverManagerDataSource source(String user, String password) {
    String base =
        System.getenv()
            .getOrDefault("P03_TEST_DATABASE_URL", "jdbc:postgresql://127.0.0.1:5432/algalyst_dev");
    return new DriverManagerDataSource(
        base + (base.contains("?") ? "&" : "?") + "currentSchema=" + schema, user, password);
  }

  private void migrations(String target) {
    var config =
        Flyway.configure()
            .dataSource(owner.getDataSource())
            .schemas(schema)
            .defaultSchema(schema)
            .placeholders(Map.of("appRole", "algalyst_app"));
    if (target != null) {
      config.target(target);
    }
    config.load().migrate();
  }

  @AfterEach
  void discard() {
    if (owner != null) {
      owner.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  @Test
  void freshInstallationAndUpgradeFromPhaseThreeBothWork() {
    assertEquals(
        List.of("1", "2", "3"),
        owner.queryForList(
            "SELECT version FROM flyway_schema_history WHERE version IS NOT NULL AND success ORDER BY installed_rank",
            String.class));
    owner.execute("DROP SCHEMA " + schema + " CASCADE");
    migrations(null);
    assertEquals(0, count("users"));
    assertThrows(DataAccessException.class, () -> jdbc.update("DELETE FROM users"));
    assertThrows(DataAccessException.class, () -> jdbc.update("UPDATE users SET id = id"));
  }

  @Test
  void normalizationPreservesStableIdentity() {
    assertEquals("+919876543210", PhoneNumber.normalize("98765 43210"));
    assertEquals("+919876543210", PhoneNumber.normalize("0091 (98765) 43210"));
    assertThrows(
        IllegalArgumentException.class, () -> PhoneNumber.normalize("phone private value"));
    Grant first = login(phone);
    clock.advance(Duration.ofSeconds(61));
    Grant second = login("+1 (202) 555-0123");
    assertEquals(first.profile().id(), second.profile().id());
    assertEquals(1, count("users"));
  }

  @Test
  void expiryCooldownAndResendInvalidatePriorCodes() {
    Challenge first = identity.request(phone, Channel.SMS, client, null);
    clock.advance(Duration.ofSeconds(59));
    for (int i = 0; i < 12; i++) {
      AuthFailure cooldown =
          assertThrows(AuthFailure.class, () -> identity.request(phone, Channel.SMS, client, null));
      assertEquals(429, cooldown.status());
      assertEquals("OTP_COOLDOWN", cooldown.code());
      assertEquals(1, cooldown.retryAfterSeconds());
    }
    clock.advance(Duration.ofSeconds(2));
    Challenge second = identity.request(phone, Channel.SMS, client, null);
    assertThrows(AuthFailure.class, () -> identity.verify(first.id(), "123456", client, null));
    clock.advance(Duration.ofMinutes(5));
    assertThrows(AuthFailure.class, () -> identity.verify(second.id(), "123456", client, null));
    assertEquals(0, count("sessions"));
  }

  @Test
  void attemptsAreCommittedAndSingleUseIsEnforced() {
    Challenge challenge = identity.request(phone, Channel.SMS, client, null);
    for (int i = 0; i < 5; i++) {
      assertThrows(
          AuthFailure.class, () -> identity.verify(challenge.id(), "000000", client, null));
    }
    assertEquals(
        5,
        jdbc.queryForObject(
            "SELECT attempts FROM otp_challenges WHERE id = ?", Integer.class, challenge.id()));
    assertThrows(AuthFailure.class, () -> identity.verify(challenge.id(), "123456", client, null));
    clock.advance(Duration.ofSeconds(61));
    Challenge next = identity.request(phone, Channel.SMS, client, null);
    identity.verify(next.id(), "123456", client, null);
    assertThrows(AuthFailure.class, () -> identity.verify(next.id(), "123456", client, null));
    assertEquals(1, count("sessions"));
  }

  @Test
  void concurrentVerificationCreatesOneUserAndSession() throws Exception {
    Challenge challenge = identity.request(phone, Channel.SMS, client, null);
    CountDownLatch start = new CountDownLatch(1);
    AtomicInteger successes = new AtomicInteger();
    try (var executor = Executors.newFixedThreadPool(2)) {
      java.util.concurrent.Callable<Void> verify =
          () -> {
            if (!start.await(10, TimeUnit.SECONDS)) {
              throw new IllegalStateException("test timeout");
            }
            try {
              identity.verify(challenge.id(), "123456", client, null);
              successes.incrementAndGet();
            } catch (AuthFailure expected) {
              assertEquals("INVALID_CODE", expected.code());
            }
            return null;
          };
      var first = executor.submit(verify);
      var second = executor.submit(verify);
      start.countDown();
      first.get(20, TimeUnit.SECONDS);
      second.get(20, TimeUnit.SECONDS);
    }
    assertEquals(1, successes.get());
    assertEquals(1, count("users"));
    assertEquals(1, count("sessions"));
  }

  @Test
  void providerFailureCannotAuthenticateAndFallbackIsExplicit() {
    failDelivery = true;
    assertEquals(
        503,
        assertThrows(AuthFailure.class, () -> identity.request(phone, Channel.SMS, client, null))
            .status());
    UUID failed = jdbc.queryForObject("SELECT id FROM otp_challenges", UUID.class);
    assertThrows(AuthFailure.class, () -> identity.verify(failed, "123456", client, null));
    assertEquals(Channel.SMS, delivered);
    assertEquals(0, count("users"));
    clock.advance(Duration.ofSeconds(61));
    failDelivery = false;
    identity.request(phone, Channel.WHATSAPP, client, null);
    assertEquals(Channel.WHATSAPP, delivered);
  }

  @Test
  void phoneRateLimitSurvivesChangedIpAndDevice() {
    for (int i = 0; i < 5; i++) {
      identity.request(phone, Channel.SMS, new Client("ip-" + i, "device-" + i, "rate-test"), null);
      clock.advance(Duration.ofSeconds(61));
    }
    AuthFailure limited =
        assertThrows(
            AuthFailure.class,
            () ->
                identity.request(
                    phone, Channel.SMS, new Client("new-ip", "new-device", "rate-test"), null));
    assertEquals(429, limited.status());
    assertEquals("PHONE_RATE_LIMITED", limited.code());
    identity.request(
        "+12025550124", Channel.SMS, new Client("new-ip", "new-device", "rate-test"), null);
    assertTrue(limited.retryAfterSeconds() > 60);
    clock.advance(Duration.ofSeconds(limited.retryAfterSeconds()));
    identity.request(phone, Channel.SMS, client, null);
  }

  @Test
  void sharedDeviceLimitWinsWhenPhoneLimitIsAlsoExhausted() {
    for (String number : List.of(phone, "+12025550124")) {
      for (int i = 0; i < 5; i++) {
        identity.request(number, Channel.SMS, client, null);
        clock.advance(Duration.ofSeconds(61));
      }
    }
    AuthFailure combined =
        assertThrows(AuthFailure.class, () -> identity.request(phone, Channel.SMS, client, null));
    assertEquals("RATE_LIMITED", combined.code());
    AuthFailure another =
        assertThrows(
            AuthFailure.class, () -> identity.request("+12025550125", Channel.SMS, client, null));
    assertEquals("RATE_LIMITED", another.code());
  }

  @Test
  void ipRateLimitSurvivesChangedPhoneAndDevice() {
    for (int i = 0; i < 20; i++) {
      identity.request(
          "+1202555%04d".formatted(i),
          Channel.SMS,
          new Client("same-ip", "device-" + i, "rate-test"),
          null);
    }
    assertEquals(
        429,
        assertThrows(
                AuthFailure.class,
                () ->
                    identity.request(
                        "+12025559999",
                        Channel.SMS,
                        new Client("same-ip", "another-device", "rate-test"),
                        null))
            .status());
  }

  @Test
  void deviceRateLimitSurvivesChangedPhoneAndIp() {
    for (int i = 0; i < 10; i++) {
      identity.request(
          "+1202555%04d".formatted(i),
          Channel.SMS,
          new Client("ip-" + i, "same-device", "rate-test"),
          null);
    }
    assertEquals(
        429,
        assertThrows(
                AuthFailure.class,
                () ->
                    identity.request(
                        "+12025559999",
                        Channel.SMS,
                        new Client("another-ip", "same-device", "rate-test"),
                        null))
            .status());
  }

  @Test
  void refreshRotatesTokensAndReplayRevokesTheFamily() {
    Grant original = login(phone);
    clock.advance(Duration.ofMinutes(16));
    assertNull(sessions.authenticate(original.accessToken()));
    Grant renewed = sessions.refresh(original.refreshToken(), client);
    assertNotNull(sessions.authenticate(renewed.accessToken()));
    assertNotEquals(original.refreshToken(), renewed.refreshToken());
    assertThrows(AuthFailure.class, () -> sessions.refresh(original.refreshToken(), client));
    assertNull(sessions.authenticate(renewed.accessToken()));
    assertNotNull(
        jdbc.queryForObject("SELECT revoked_at FROM sessions", java.time.OffsetDateTime.class));
  }

  @Test
  void listingAndRevocationAreOwnedByTheCurrentUser() {
    Grant first = login(phone);
    clock.advance(Duration.ofSeconds(61));
    Grant second = login(phone);
    Grant other = login("+12025550124");
    Principal actor = sessions.authenticate(first.accessToken());
    Principal secondPrincipal = sessions.authenticate(second.accessToken());
    Principal otherPrincipal = sessions.authenticate(other.accessToken());
    assertEquals(2, sessions.list(actor, new PageRequest(0, 1)).total());
    assertEquals(1, sessions.list(actor, new PageRequest(0, 1)).items().size());
    assertThrows(
        ApiFailure.class,
        () -> sessions.revoke(actor, otherPrincipal.sessionId(), client.requestId()));
    sessions.revoke(actor, secondPrincipal.sessionId(), client.requestId());
    assertNull(sessions.authenticate(second.accessToken()));
    assertNotNull(sessions.authenticate(other.accessToken()));
  }

  @Test
  void verifiedPhoneChangePreservesIdentityAndRevokesEveryOldSession() {
    Grant first = login(phone);
    clock.advance(Duration.ofSeconds(61));
    Grant second = login(phone);
    Principal actor = sessions.authenticate(first.accessToken());
    Challenge change = identity.request("+12025550124", Channel.SMS, client, actor);
    assertThrows(AuthFailure.class, () -> identity.verify(change.id(), "123456", client, null));
    Grant updated = identity.verify(change.id(), "123456", client, actor);
    assertEquals(first.profile().id(), updated.profile().id());
    assertEquals("+12025550124", updated.profile().phone());
    assertNull(sessions.authenticate(first.accessToken()));
    assertNull(sessions.authenticate(second.accessToken()));
    assertNotNull(sessions.authenticate(updated.accessToken()));
    assertEquals(
        2,
        jdbc.queryForObject(
            "SELECT count(*) FROM record_versions WHERE entity_type = 'user'", Integer.class));
  }

  @Test
  void phoneChangeRequiresRecentAndStillActiveAuthentication() {
    Grant grant = login(phone);
    Principal actor = sessions.authenticate(grant.accessToken());
    Challenge change = identity.request("+12025550124", Channel.SMS, client, actor);
    sessions.revoke(actor, actor.sessionId(), client.requestId());
    assertThrows(AuthFailure.class, () -> identity.verify(change.id(), "123456", client, actor));
    assertEquals(phone, sessions.profile(grant.profile().id()).phone());
    clock.advance(Duration.ofMinutes(16));
    assertEquals(
        "RECENT_LOGIN_REQUIRED",
        assertThrows(
                AuthFailure.class,
                () -> identity.request("+12025550125", Channel.SMS, client, actor))
            .code());
  }

  @Test
  void phoneChangeCannotMergeAnotherExistingIdentity() {
    Grant own = login(phone);
    Grant other = login("+12025550124");
    clock.advance(Duration.ofSeconds(61));
    Principal actor = sessions.authenticate(own.accessToken());
    Challenge change = identity.request("+12025550124", Channel.SMS, client, actor);
    assertEquals(
        409,
        assertThrows(AuthFailure.class, () -> identity.verify(change.id(), "123456", client, actor))
            .status());
    assertEquals(phone, sessions.profile(own.profile().id()).phone());
    assertEquals("+12025550124", sessions.profile(other.profile().id()).phone());
    assertEquals(2, count("users"));
  }

  @Test
  void auditFailureRollsBackUserSessionAndChallengeConsumption() {
    Challenge challenge = identity.request(phone, Channel.SMS, client, null);
    owner.execute("REVOKE INSERT ON audit_events FROM algalyst_app");
    assertThrows(
        DataAccessException.class, () -> identity.verify(challenge.id(), "123456", client, null));
    assertEquals(0, count("users"));
    assertEquals(0, count("sessions"));
    assertNull(
        jdbc.queryForObject(
            "SELECT consumed_at FROM otp_challenges", java.time.OffsetDateTime.class));
    owner.execute("GRANT INSERT ON audit_events TO algalyst_app");
    identity.verify(challenge.id(), "123456", client, null);
    assertEquals(1, count("users"));
  }

  @Test
  void technicalCleanupIsBoundedAndNeverPurgesBusinessHistory() {
    Grant grant = login(phone);
    jdbc.update(
        """
        INSERT INTO otp_challenges (id, phone, purpose, code_hash, delivery_state, channel, created_at, expires_at)
        SELECT gen_random_uuid(), ?, 'LOGIN', ?, 'FAILED', 'SMS', ?, ? FROM generate_series(1, 601)
        """,
        "+12025550125",
        "a".repeat(64),
        clock.instant().minus(Duration.ofDays(3)).atOffset(java.time.ZoneOffset.UTC),
        clock.instant().minus(Duration.ofDays(2)).atOffset(java.time.ZoneOffset.UTC));
    identity.cleanup();
    assertEquals(102, count("otp_challenges"));
    assertEquals(1, count("users"));
    clock.advance(Duration.ofDays(31));
    identity.cleanup();
    assertEquals(0, count("sessions"));
    assertEquals(0, count("session_refresh_tokens"));
    assertEquals(1, count("users"));
    assertTrue(count("audit_events") >= 2);
    assertFalse(grant.toString().contains(grant.accessToken()));
  }

  private Grant login(String value) {
    Challenge challenge = identity.request(value, Channel.SMS, client, null);
    return identity.verify(challenge.id(), "123456", client, null);
  }

  private int count(String table) {
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
  }
}
