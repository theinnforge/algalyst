package com.algalyst.identity;

import com.algalyst.identity.AuthData.Client;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AuthRateLimits {
  public record Decision(boolean allowed, boolean phoneOnly) {}

  private final JdbcTemplate jdbc;
  private final AuthSecrets secrets;
  private final Clock clock;

  public AuthRateLimits(JdbcTemplate jdbc, AuthSecrets secrets, Clock clock) {
    this.jdbc = jdbc;
    this.secrets = secrets;
    this.clock = clock;
  }

  public boolean allow(
      String operation, String phone, Client client, int phoneLimit, int ipLimit, int deviceLimit) {
    return check(operation, phone, client, phoneLimit, ipLimit, deviceLimit).allowed();
  }

  public Decision check(
      String operation, String phone, Client client, int phoneLimit, int ipLimit, int deviceLimit) {
    boolean ip = increment(operation + ":ip:" + client.ip()) <= ipLimit;
    boolean device = increment(operation + ":device:" + client.device()) <= deviceLimit;
    boolean number = phone == null || increment(operation + ":phone:" + phone) <= phoneLimit;
    return new Decision(ip && device && number, ip && device && !number);
  }

  public long retryAfterSeconds() {
    long nextHour = (Math.floorDiv(clock.millis(), 3_600_000) + 1) * 3_600_000;
    return Math.max(1, (nextHour - clock.millis() + 999) / 1000);
  }

  private int increment(String key) {
    long nextHour = (Math.floorDiv(clock.millis(), 3_600_000) + 1) * 3_600_000;
    OffsetDateTime now = clock.instant().atOffset(ZoneOffset.UTC);
    return jdbc.queryForObject(
        """
        INSERT INTO auth_rate_limits (key_hash, requests, expires_at) VALUES (?, 1, ?)
        ON CONFLICT (key_hash) DO UPDATE SET
          requests = CASE WHEN auth_rate_limits.expires_at <= ? THEN 1
                          ELSE auth_rate_limits.requests + 1 END,
          expires_at = CASE WHEN auth_rate_limits.expires_at <= ? THEN EXCLUDED.expires_at
                            ELSE auth_rate_limits.expires_at END
        RETURNING requests
        """,
        Integer.class,
        secrets.keyed(key),
        OffsetDateTime.ofInstant(java.time.Instant.ofEpochMilli(nextHour), ZoneOffset.UTC),
        now,
        now);
  }
}
