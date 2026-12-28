package com.algalyst.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BusinessApplicationTest {
  @Autowired JdbcTemplate jdbc;
  @LocalServerPort int port;

  @Test
  void runtimeCannotMigrateOrReadIdentityTables() {
    assertEquals("business", jdbc.queryForObject("SELECT current_schema()", String.class));
    assertFalse(
        jdbc.queryForObject(
            "SELECT has_schema_privilege(current_schema(), 'CREATE')", Boolean.class));
    assertFalse(
        jdbc.queryForObject("SELECT to_regclass('algalyst.users') IS NOT NULL", Boolean.class));
  }

  @Test
  void healthIsIndependentOfIdentity() {
    assertEquals(
        "{\"status\":\"UP\"}",
        RestClient.create()
            .get()
            .uri("http://127.0.0.1:" + port + "/api/v1/health")
            .retrieve()
            .body(String.class));
  }

  @Autowired Onboarding onboarding;

  @Test
  @Transactional
  void retryReusesTheOriginalEnrollmentAndOneAuditEvent() {
    var actor = UUID.randomUUID();
    var owner = UUID.randomUUID();
    var key = UUID.randomUUID();
    var input = new Onboarding.Input("Business", "Property", "pg-" + key, "Asia/Kolkata", owner);
    var created = onboarding.create(actor, key, "first", input);
    assertEquals(created, onboarding.create(actor, key, "retry", input));
    assertEquals(created, onboarding.get(created.id()));
    assertEquals(
        1,
        jdbc.queryForObject(
            """
            SELECT count(*) FROM onboarding_events e
            JOIN business_memberships m ON m.id=e.membership_id
            WHERE e.business_id=? AND e.actor_id=? AND e.request_id='first'
            AND m.user_id=? AND m.role='OWNER'
            """,
            Integer.class,
            created.id(),
            actor,
            owner));
    var changed = new Onboarding.Input("Other", "Property", "pg-" + key, "Asia/Kolkata", owner);
    assertEquals(
        409,
        assertThrows(
                ResponseStatusException.class,
                () -> onboarding.create(actor, key, "conflict", changed))
            .getStatusCode()
            .value());
  }

  @Test
  void anonymousReadCannotProbeBusinessIds() {
    var error =
        assertThrows(
            org.springframework.web.client.HttpClientErrorException.class,
            () ->
                RestClient.create()
                    .get()
                    .uri(
                        "http://127.0.0.1:"
                            + port
                            + "/api/v1/platform/businesses/"
                            + UUID.randomUUID())
                    .retrieve()
                    .toBodilessEntity());
    assertEquals(401, error.getStatusCode().value());
  }
}
