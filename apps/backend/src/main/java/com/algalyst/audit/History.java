package com.algalyst.audit;

import com.algalyst.foundation.ActorContext;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class History {
  public enum Action {
    CREATE,
    UPDATE,
    ARCHIVE,
    RESTORE
  }

  public record Change(
      String entityType,
      UUID entityId,
      long version,
      Action action,
      SafeSnapshot before,
      SafeSnapshot after) {
    public Change {
      if (entityType == null || !entityType.matches("[a-z][a-z0-9_]{0,63}") || version < 0) {
        throw new IllegalArgumentException("Invalid history reference");
      }
      Objects.requireNonNull(entityId);
      Objects.requireNonNull(action);
      Objects.requireNonNull(before);
      Objects.requireNonNull(after);
    }
  }

  private final JdbcTemplate jdbc;
  private final Clock clock;

  public History(JdbcTemplate jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  /** Must share the caller's business transaction; an audit failure rolls back that operation. */
  public UUID append(ActorContext actor, Change change) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()
        || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
      throw new IllegalStateException("History requires a writable transaction");
    }
    UUID eventId = UUID.randomUUID();
    OffsetDateTime now = clock.instant().atOffset(ZoneOffset.UTC);
    jdbc.update(
        """
        INSERT INTO audit_events
          (id, business_id, property_id, actor_id, action, entity_type, entity_id,
           request_id, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        eventId,
        actor.scope().businessId(),
        actor.scope().propertyId(),
        actor.actorId(),
        change.action().name(),
        change.entityType(),
        change.entityId(),
        actor.requestId(),
        now);
    jdbc.update(
        """
        INSERT INTO record_versions
          (id, audit_event_id, business_id, property_id, entity_type, entity_id, version,
           before_snapshot, after_snapshot, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?)
        """,
        UUID.randomUUID(),
        eventId,
        actor.scope().businessId(),
        actor.scope().propertyId(),
        change.entityType(),
        change.entityId(),
        change.version(),
        change.before().json(),
        change.after().json(),
        now);
    if (change.action() == Action.ARCHIVE || change.action() == Action.RESTORE) {
      jdbc.update(
          """
          INSERT INTO archive_records
            (id, audit_event_id, business_id, property_id, entity_type, entity_id, version,
             action, retained_snapshot, created_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)
          """,
          UUID.randomUUID(),
          eventId,
          actor.scope().businessId(),
          actor.scope().propertyId(),
          change.entityType(),
          change.entityId(),
          change.version(),
          change.action().name(),
          change.before().json(),
          now);
    }
    return eventId;
  }
}
