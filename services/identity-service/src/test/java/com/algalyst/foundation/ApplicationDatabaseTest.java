package com.algalyst.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Boots the actual application with real migrations and least-privilege database credentials. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "algalyst.scheduling.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ActiveProfiles("database-test")
class ApplicationDatabaseTest {
  private static final String SCHEMA = "p03_test_" + UUID.randomUUID().toString().replace("-", "");
  private static final String BASE =
      System.getenv()
          .getOrDefault("P03_TEST_DATABASE_URL", "jdbc:postgresql://127.0.0.1:5432/algalyst_dev");

  @LocalServerPort private int port;
  @Autowired private JdbcTemplate jdbc;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry properties) {
    properties.add("algalyst.auth.delivery", () -> "disabled");
    properties.add("algalyst.auth.cookie-secure", () -> "true");
    properties.add(
        "spring.datasource.url",
        () -> BASE + (BASE.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
    properties.add("spring.datasource.username", () -> "algalyst_app");
    properties.add("spring.datasource.password", () -> "synthetic-local-app");
    properties.add("spring.flyway.url", () -> BASE);
    properties.add("spring.flyway.user", () -> "algalyst_migrator");
    properties.add("spring.flyway.password", () -> "synthetic-local-migrator");
    properties.add("spring.flyway.default-schema", () -> SCHEMA);
    properties.add("spring.flyway.schemas", () -> SCHEMA);
    properties.add("spring.flyway.placeholders.appRole", () -> "algalyst_app");
  }

  @Test
  void actualApplicationStartsWithMigratedDatabaseAndApplicationRole() throws Exception {
    assertEquals("algalyst_app", jdbc.queryForObject("SELECT current_user", String.class));
    assertEquals("UTC", jdbc.queryForObject("SHOW TIME ZONE", String.class));
    assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM audit_events", Integer.class));
    try (HttpClient client = HttpClient.newHttpClient()) {
      HttpResponse<String> response =
          client.send(
              HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/health"))
                  .GET()
                  .build(),
              HttpResponse.BodyHandlers.ofString());
      assertEquals(200, response.statusCode());
      assertEquals("{\"status\":\"UP\"}", response.body());
      assertTrue(response.headers().firstValue("X-Request-ID").isPresent());
    }
  }

  @AfterAll
  static void discardOnlyTestSchema() {
    new JdbcTemplate(
            new DriverManagerDataSource(BASE, "algalyst_migrator", "synthetic-local-migrator"))
        .execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
  }
}
