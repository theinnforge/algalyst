package com.algalyst.foundation;

import com.algalyst.foundation.api.ApiFailure;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Idempotency {
  public record Response(int status, String body) {
    public Response {
      if (status < 200 || status > 299 || body == null || body.length() > 65536) {
        throw new IllegalArgumentException("Invalid replay response");
      }
    }
  }

  private record Existing(String hash, Integer status, String body) {}

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;
  private final Clock clock;
  private final Duration retention;
  private final int cleanupBatchSize;

  public Idempotency(
      JdbcTemplate jdbc,
      PlatformTransactionManager transactionManager,
      Clock clock,
      @Value("${algalyst.idempotency.retention:PT24H}") String retentionValue,
      @Value("${algalyst.idempotency.cleanup-batch-size:500}") int cleanupBatchSize) {
    Duration retention = Duration.parse(retentionValue);
    if (retention.compareTo(Duration.ofHours(24)) < 0
        || cleanupBatchSize < 1
        || cleanupBatchSize > 1000) {
      throw new IllegalArgumentException("Invalid technical retention configuration");
    }
    this.jdbc = jdbc;
    this.transactions = new TransactionTemplate(transactionManager);
    this.clock = clock;
    this.retention = retention;
    this.cleanupBatchSize = cleanupBatchSize;
  }

  /**
   * Recheck authorization/input on retries; validate mutable business state inside the operation.
   */
  public Response execute(
      ActorContext actor,
      String operation,
      String key,
      byte[] requestBody,
      Runnable authorizeAndValidate,
      Supplier<Response> operationBody) {
    Objects.requireNonNull(actor);
    Objects.requireNonNull(requestBody);
    if (operation == null
        || !operation.matches("[A-Za-z0-9/_.:-]{1,128}")
        || key == null
        || !key.matches("[A-Za-z0-9._:-]{1,128}")) {
      throw new IllegalArgumentException("Invalid idempotency input");
    }
    String hash = fingerprint(operation, requestBody);
    return Objects.requireNonNull(
        transactions.execute(status -> {
          authorizeAndValidate.run();
          UUID id = UUID.randomUUID();
          OffsetDateTime now = clock.instant().atOffset(ZoneOffset.UTC);
          UUID claimedId =
              jdbc.queryForObject(
                  """
                  INSERT INTO idempotency_records
                    (id, business_id, property_id, actor_id, operation, idempotency_key,
                     request_hash, created_at, expires_at)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                  ON CONFLICT (business_id, property_id, actor_id, operation, idempotency_key)
                  DO UPDATE SET idempotency_key = EXCLUDED.idempotency_key
                  RETURNING id
                  """,
                  UUID.class,
                  id,
                  actor.scope().businessId(),
                  actor.scope().propertyId(),
                  actor.actorId(),
                  operation,
                  key,
                  hash,
                  now,
                  now.plus(retention));
          // The upsert holds the conflicting row lock until commit, including against cleanup.
          if (!id.equals(claimedId)) {
            Existing existing =
                jdbc.queryForObject(
                    """
                    SELECT request_hash, response_status, response_body FROM idempotency_records
                    WHERE business_id IS NOT DISTINCT FROM ?
                      AND property_id IS NOT DISTINCT FROM ? AND actor_id = ?
                      AND operation = ? AND idempotency_key = ? FOR UPDATE
                    """,
                    (rs, row) ->
                        new Existing(
                            rs.getString(1), rs.getObject(2, Integer.class), rs.getString(3)),
                    actor.scope().businessId(),
                    actor.scope().propertyId(),
                    actor.actorId(),
                    operation,
                    key);
            if (existing == null || !hash.equals(existing.hash()) || existing.status() == null) {
              throw ApiFailure.conflict();
            }
            return new Response(existing.status(), existing.body());
          }
          Response response = Objects.requireNonNull(operationBody.get());
          VersionedWrites.requireOne(
              jdbc.update(
                  """
                  UPDATE idempotency_records
                  SET response_status = ?, response_body = ?, expires_at = ? WHERE id = ?
                  """,
                  response.status(),
                  response.body(),
                  clock.instant().plus(retention).atOffset(ZoneOffset.UTC),
                  id));
          return response;
        }));
  }

  /** One bounded batch of short-lived replay data. History tables are never touched. */
  @Scheduled(fixedDelayString = "${algalyst.idempotency.cleanup-delay:PT15M}")
  public void cleanup() {
    transactions.executeWithoutResult(status ->
        jdbc.update(
            """
            DELETE FROM idempotency_records WHERE id IN
              (SELECT id FROM idempotency_records WHERE expires_at <= ?
               ORDER BY expires_at, id LIMIT ? FOR UPDATE SKIP LOCKED)
            """,
            clock.instant().atOffset(ZoneOffset.UTC),
            cleanupBatchSize));
  }

  private static String fingerprint(String operation, byte[] payload) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(operation.getBytes(StandardCharsets.UTF_8));
      digest.update((byte) 0);
      return HexFormat.of().formatHex(digest.digest(payload));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 unavailable", exception);
    }
  }
}
