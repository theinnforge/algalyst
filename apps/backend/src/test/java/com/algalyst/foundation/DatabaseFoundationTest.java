package com.algalyst.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.algalyst.audit.History;
import com.algalyst.audit.SafeSnapshot;
import com.algalyst.foundation.api.ApiFailure;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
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
import org.springframework.transaction.support.TransactionTemplate;

/** Real PostgreSQL is mandatory: this class never substitutes H2 or skips without a database. */
class DatabaseFoundationTest {
  private static final Clock NOW =
      Clock.fixed(Instant.parse("2026-12-13T12:00:00Z"), ZoneOffset.UTC);
  private final ActorContext actor =
      new ActorContext(
          new Scope(UUID.randomUUID(), UUID.randomUUID()), UUID.randomUUID(), "test-request");
  private String schema;
  private JdbcTemplate owner;
  private JdbcTemplate app;
  private DataSourceTransactionManager manager;
  private TransactionTemplate transactions;
  private History history;
  private Idempotency idempotency;

  @BeforeEach
  void prepare() {
    schema = "p03_test_" + UUID.randomUUID().toString().replace("-", "");
    owner = new JdbcTemplate(source("algalyst_migrator", "synthetic-local-migrator"));
    migrate(null);
    app = new JdbcTemplate(source("algalyst_app", "synthetic-local-app"));
    manager = new DataSourceTransactionManager(app.getDataSource());
    transactions = new TransactionTemplate(manager);
    history = new History(app, NOW);
    idempotency = new Idempotency(app, manager, NOW, "PT24H", 2);
    // A test-only scoped aggregate proves reusable foundations without shipping a business feature.
    owner.execute(
        """
        CREATE TABLE fixture_records (
          id uuid PRIMARY KEY, business_id uuid NOT NULL, property_id uuid NOT NULL,
          version bigint NOT NULL DEFAULT 0, archived boolean NOT NULL DEFAULT false,
          amount_paise bigint NOT NULL, private_note text NOT NULL)
        """);
    owner.execute("GRANT SELECT, INSERT, UPDATE ON fixture_records TO algalyst_app");
  }

  @AfterEach
  void discardOnlyTestSchema() {
    if (owner != null && schema != null) {
      owner.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  private DriverManagerDataSource source(String user, String password) {
    String base =
        System.getenv()
            .getOrDefault("P03_TEST_DATABASE_URL", "jdbc:postgresql://127.0.0.1:5432/algalyst_dev");
    String url = base + (base.contains("?") ? "&" : "?") + "currentSchema=" + schema;
    return new DriverManagerDataSource(url, user, password);
  }

  private void migrate(String target) {
    var configuration =
        Flyway.configure()
            .dataSource(owner.getDataSource())
            .schemas(schema)
            .defaultSchema(schema)
            .placeholders(Map.of("appRole", "algalyst_app"));
    if (target != null) {
      configuration.target(target);
    }
    configuration.load().migrate();
  }

  @Test
  void cleanInstallAndUpgradePreserveHistoryAndSetPrivileges() {
    assertEquals(
        List.of("1", "2"),
        owner.queryForList(
            """
            SELECT version FROM flyway_schema_history
            WHERE success AND version IS NOT NULL ORDER BY installed_rank
            """,
            String.class));
    owner.execute("DROP SCHEMA " + schema + " CASCADE");
    migrate("1");
    UUID id = UUID.randomUUID();
    owner.update(
        """
        INSERT INTO audit_events
          (id, business_id, property_id, actor_id, action, entity_type, entity_id, request_id, created_at)
        VALUES (?, ?, ?, ?, 'CREATE', 'fixture', ?, 'prior-version', now())
        """,
        id,
        actor.scope().businessId(),
        actor.scope().propertyId(),
        actor.actorId(),
        UUID.randomUUID());
    migrate(null);
    assertEquals(id, app.queryForObject("SELECT id FROM audit_events", UUID.class));
    assertThrows(DataAccessException.class, () -> app.update("DELETE FROM audit_events"));
    assertThrows(DataAccessException.class, () -> app.execute("CREATE TABLE forbidden (id int)"));
    assertThrows(DataAccessException.class, () -> app.execute("SET ROLE algalyst_migrator"));
    assertFalse(
        app.queryForObject(
            "SELECT rolsuper OR rolbypassrls FROM pg_roles WHERE rolname = current_user",
            Boolean.class));
  }

  @Test
  void historyScopeMustMatchItsAuditEventAtTheDatabaseBoundary() {
    UUID event = UUID.randomUUID();
    UUID entity = UUID.randomUUID();
    app.update(
        """
        INSERT INTO audit_events
          (id, business_id, property_id, actor_id, action, entity_type, entity_id, request_id, created_at)
        VALUES (?, ?, ?, ?, 'CREATE', 'fixture', ?, 'scope-check', now())
        """,
        event,
        actor.scope().businessId(),
        actor.scope().propertyId(),
        actor.actorId(),
        entity);
    DataAccessException failure =
        assertThrows(
            DataAccessException.class,
            () ->
                app.update(
                    """
                    INSERT INTO record_versions
                      (id, audit_event_id, business_id, property_id, entity_type, entity_id,
                       version, before_snapshot, after_snapshot, created_at)
                    VALUES
                      (?, ?, ?, ?, 'fixture', ?, 0, '{}'::jsonb, '{}'::jsonb, now())
                    """,
                    UUID.randomUUID(),
                    event,
                    UUID.randomUUID(),
                    actor.scope().propertyId(),
                    entity));
    assertEquals(
        "23503",
        assertInstanceOf(SQLException.class, failure.getMostSpecificCause()).getSQLState());
  }

  @Test
  void globalAndBusinessScopesHaveDistinctRetryKeysAndValidHistory() {
    for (Scope scope : List.of(Scope.global(), Scope.business(actor.scope().businessId()))) {
      ActorContext context = new ActorContext(scope, actor.actorId(), "scope-test");
      UUID entity = UUID.randomUUID();
      var response = new Idempotency.Response(201, "{}");
      assertEquals(
          response,
          idempotency.execute(
              context,
              "POST:fixture",
              "same-key",
              bytes("payload"),
              () -> {},
              () -> {
                history.append(context, change(entity, 0, History.Action.CREATE, false));
                return response;
              }));
      assertEquals(
          response,
          idempotency.execute(
              context,
              "POST:fixture",
              "same-key",
              bytes("payload"),
              () -> {},
              () -> {
                throw new AssertionError("must replay within the same nullable scope");
              }));
    }
    assertEquals(2, count("idempotency_records"));
    assertEquals(2, count("record_versions"));
  }

  @Test
  void failedBusinessTransactionRollsBackMutationAndAllHistory() {
    UUID id = UUID.randomUUID();
    assertThrows(
        IllegalStateException.class,
        () ->
            transactions.executeWithoutResult(status -> {
              insert(id);
              history.append(actor, change(id, 0, History.Action.CREATE, false));
              throw new IllegalStateException("synthetic failure");
            }));
    assertEquals(0, count("fixture_records"));
    assertEquals(0, count("audit_events"));
    assertEquals(0, count("record_versions"));
    assertThrows(
        IllegalStateException.class,
        () -> history.append(actor, change(id, 0, History.Action.CREATE, false)));
  }

  @Test
  void historyIsAppendOnlyAndContainsNoPrivatePayload() {
    UUID id = UUID.randomUUID();
    transactions.executeWithoutResult(status -> {
      insert(id);
      history.append(actor, change(id, 0, History.Action.CREATE, false));
      update(id, actor.scope(), 0, true);
      history.append(actor, change(id, 1, History.Action.ARCHIVE, true));
    });
    for (String table : List.of("audit_events", "record_versions", "archive_records")) {
      assertThrows(DataAccessException.class, () -> app.update("UPDATE " + table + " SET id = id"));
      assertThrows(DataAccessException.class, () -> app.update("DELETE FROM " + table));
      assertThrows(DataAccessException.class, () -> app.execute("TRUNCATE " + table + " CASCADE"));
      assertThrows(
          DataAccessException.class,
          () -> app.execute("ALTER TABLE " + table + " ADD COLUMN forbidden int"));
    }
    String snapshots =
        app.queryForObject(
            "SELECT string_agg(after_snapshot::text, ',') FROM record_versions", String.class);
    assertTrue(snapshots.contains("redacted"));
    assertFalse(snapshots.contains("SYNTHETIC_PRIVATE_ID"));
    assertEquals(1, count("archive_records"));
    assertEquals(
        12345L, app.queryForObject("SELECT amount_paise FROM fixture_records", Long.class));
  }

  @Test
  void archiveAndRestoreRequireVersionsAndScopeAndRetainBothEvents() {
    UUID id = UUID.randomUUID();
    transactions.executeWithoutResult(status -> {
      insert(id);
      history.append(actor, change(id, 0, History.Action.CREATE, false));
      update(id, actor.scope(), 0, true);
      history.append(actor, change(id, 1, History.Action.ARCHIVE, true));
    });
    assertThrows(
        ApiFailure.class,
        () -> transactions.executeWithoutResult(status -> update(id, actor.scope(), 0, false)));
    for (Scope denied :
        List.of(
            new Scope(UUID.randomUUID(), actor.scope().propertyId()),
            new Scope(actor.scope().businessId(), UUID.randomUUID()))) {
      assertThrows(
          ApiFailure.class,
          () -> transactions.executeWithoutResult(status -> update(id, denied, 1, false)));
    }
    transactions.executeWithoutResult(status -> {
      update(id, actor.scope(), 1, false);
      history.append(actor, change(id, 2, History.Action.RESTORE, false));
    });
    assertEquals(2, count("archive_records"));
    assertEquals(3, count("record_versions"));
    assertFalse(app.queryForObject("SELECT archived FROM fixture_records", Boolean.class));
    assertThrows(
        DataAccessException.class,
        () ->
            transactions.executeWithoutResult(
                status -> history.append(actor, change(id, 2, History.Action.UPDATE, false))));
    assertEquals(3, count("audit_events"));
  }

  @Test
  void duplicateRetriesReplayAndRejectDifferentPayloadsWithoutBypassingAuthorization() {
    AtomicInteger mutations = new AtomicInteger();
    AtomicInteger validations = new AtomicInteger();
    var response = new Idempotency.Response(201, "{\"id\":\"synthetic\"}");
    assertEquals(
        response,
        idempotency.execute(
            actor,
            "POST:admission",
            "key",
            bytes("payload"),
            validations::incrementAndGet,
            () -> {
              mutations.incrementAndGet();
              return response;
            }));
    assertEquals(
        response,
        idempotency.execute(
            actor,
            "POST:admission",
            "key",
            bytes("payload"),
            validations::incrementAndGet,
            () -> {
              throw new AssertionError("must replay");
            }));
    assertEquals(1, mutations.get());
    assertEquals(2, validations.get());
    assertThrows(
        ApiFailure.class,
        () ->
            idempotency.execute(
                actor, "POST:admission", "key", bytes("different"), () -> {}, () -> response));
    assertThrows(
        ApiFailure.class,
        () ->
            idempotency.execute(
                actor,
                "POST:admission",
                "key",
                bytes("payload"),
                () -> {
                  throw ApiFailure.notFound();
                },
                () -> response));
    assertEquals(1, count("idempotency_records"));
    ActorContext other =
        new ActorContext(
            new Scope(UUID.randomUUID(), UUID.randomUUID()), UUID.randomUUID(), "another-request");
    var otherResponse = new Idempotency.Response(201, "{}");
    assertEquals(
        otherResponse,
        idempotency.execute(
            other, "POST:admission", "key", bytes("different"), () -> {}, () -> otherResponse));
  }

  @Test
  void failedIdempotentMutationCanBeRetriedWithoutPartialState() {
    UUID id = UUID.randomUUID();
    assertThrows(
        IllegalStateException.class,
        () ->
            idempotency.execute(
                actor,
                "POST:fixture",
                "retry",
                bytes("payload"),
                () -> {},
                () -> {
                  insert(id);
                  history.append(actor, change(id, 0, History.Action.CREATE, false));
                  throw new IllegalStateException("synthetic failure");
                }));
    assertEquals(0, count("fixture_records"));
    assertEquals(0, count("audit_events"));
    assertEquals(0, count("idempotency_records"));
    idempotency.execute(
        actor,
        "POST:fixture",
        "retry",
        bytes("payload"),
        () -> {},
        () -> {
          insert(id);
          history.append(actor, change(id, 0, History.Action.CREATE, false));
          return new Idempotency.Response(201, "{}");
        });
    assertEquals(1, count("fixture_records"));
    assertEquals(1, count("audit_events"));
  }

  @Test
  void concurrentDuplicateRequestsCommitExactlyOneMutation() throws Exception {
    UUID id = UUID.randomUUID();
    AtomicInteger mutations = new AtomicInteger();
    CountDownLatch inside = new CountDownLatch(1);
    CountDownLatch secondValidated = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(2)) {
      var first =
          executor.submit(() ->
              idempotency.execute(
                  actor,
                  "POST:fixture",
                  "parallel",
                  bytes("payload"),
                  () -> {},
                  () -> {
                    insert(id);
                    history.append(actor, change(id, 0, History.Action.CREATE, false));
                    mutations.incrementAndGet();
                    inside.countDown();
                    try {
                      if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("test timeout");
                      }
                    } catch (InterruptedException exception) {
                      Thread.currentThread().interrupt();
                      throw new IllegalStateException(exception);
                    }
                    return new Idempotency.Response(201, "{}");
                  }));
      try {
        assertTrue(inside.await(10, TimeUnit.SECONDS));
        var second =
            executor.submit(() ->
                idempotency.execute(
                    actor,
                    "POST:fixture",
                    "parallel",
                    bytes("payload"),
                    secondValidated::countDown,
                    () -> {
                      throw new AssertionError("must replay");
                    }));
        assertTrue(secondValidated.await(10, TimeUnit.SECONDS));
        release.countDown();
        assertEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
      } finally {
        release.countDown();
      }
    }
    assertEquals(1, mutations.get());
    assertEquals(1, count("idempotency_records"));
    assertEquals(1, count("fixture_records"));
    assertEquals(1, count("audit_events"));
  }

  @Test
  void concurrentVersionedWritesHaveOneWinnerAndOneConflict() throws Exception {
    UUID id = UUID.randomUUID();
    transactions.executeWithoutResult(status -> insert(id));
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(2)) {
      Callable<Boolean> write =
          () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
              throw new IllegalStateException("test timeout");
            }
            try {
              transactions.executeWithoutResult(status -> {
                update(id, actor.scope(), 0, true);
                history.append(actor, change(id, 1, History.Action.ARCHIVE, true));
              });
              return true;
            } catch (ApiFailure conflict) {
              return false;
            }
          };
      var first = executor.submit(write);
      var second = executor.submit(write);
      try {
        assertTrue(ready.await(10, TimeUnit.SECONDS));
      } finally {
        start.countDown();
      }
      assertTrue(first.get(15, TimeUnit.SECONDS) ^ second.get(15, TimeUnit.SECONDS));
    }
    assertEquals(1L, app.queryForObject("SELECT version FROM fixture_records", Long.class));
    assertEquals(1, count("audit_events"));
  }

  @Test
  void cleanupIsBoundedAndNeverDeletesPermanentHistory() {
    UUID id = UUID.randomUUID();
    transactions.executeWithoutResult(status -> {
      insert(id);
      history.append(actor, change(id, 0, History.Action.CREATE, false));
    });
    for (int i = 0; i < 5; i++) {
      idempotency.execute(
          actor,
          "POST:fixture",
          "cleanup-" + i,
          bytes("payload"),
          () -> {},
          () -> new Idempotency.Response(201, "{}"));
    }
    idempotency.cleanup();
    assertEquals(5, count("idempotency_records"));
    Idempotency later =
        new Idempotency(app, manager, Clock.offset(NOW, Duration.ofDays(2)), "PT24H", 2);
    later.cleanup();
    assertEquals(3, count("idempotency_records"));
    later.cleanup();
    later.cleanup();
    assertEquals(0, count("idempotency_records"));
    assertEquals(1, count("audit_events"));
    assertEquals(1, count("record_versions"));
  }

  private void insert(UUID id) {
    app.update(
        "INSERT INTO fixture_records VALUES (?, ?, ?, 0, false, 12345, 'SYNTHETIC_PRIVATE_ID')",
        id,
        actor.scope().businessId(),
        actor.scope().propertyId());
  }

  private void update(UUID id, Scope scope, long version, boolean archive) {
    VersionedWrites.requireOne(
        app.update(
            """
            UPDATE fixture_records SET version = version + 1, archived = ?
            WHERE id = ? AND business_id = ? AND property_id = ? AND version = ? AND archived = ?
            """,
            archive,
            id,
            scope.businessId(),
            scope.propertyId(),
            version,
            !archive));
  }

  private History.Change change(UUID id, long version, History.Action action, boolean archived) {
    return new History.Change(
        "fixture",
        id,
        version,
        action,
        SafeSnapshot.redacted(),
        SafeSnapshot.lifecycle(version, archived));
  }

  private int count(String table) {
    return app.queryForObject("SELECT count(*) FROM " + table, Integer.class);
  }

  private static byte[] bytes(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }
}
