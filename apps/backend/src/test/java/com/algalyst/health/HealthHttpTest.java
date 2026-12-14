package com.algalyst.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.algalyst.foundation.FoundationConfiguration;
import com.algalyst.foundation.api.ApiErrors;
import com.algalyst.foundation.api.ApiFailure;
import com.algalyst.foundation.api.RequestIds;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(
    classes = HealthHttpTest.HealthOnlyApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("health-isolated-test")
class HealthHttpTest {
  @Configuration(proxyBeanMethods = false)
  @Profile("health-isolated-test")
  @EnableAutoConfiguration(
      excludeName = {
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration",
        "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
        "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration"
      })
  @Import({
    HealthController.class,
    RequestIds.class,
    ApiErrors.class,
    FoundationConfiguration.class,
    TestEndpoints.class
  })
  static class HealthOnlyApplication {}

  @RestController
  @Profile("health-isolated-test")
  static class TestEndpoints {
    record Input(@NotBlank String value) {}

    @PostMapping("/api/v1/test-only/validate")
    void validate(@Valid @RequestBody Input input) {}

    @GetMapping("/api/v1/test-only/conflict")
    void conflict() {
      throw ApiFailure.conflict();
    }

    @GetMapping("/api/v1/test-only/unexpected")
    void unexpected() {
      throw new IllegalStateException("SYNTHETIC_PRIVATE_ID");
    }
  }

  @LocalServerPort private int port;

  @Test
  void healthReturnsOnlyPublicStatusWithoutExternalServices() throws Exception {
    try (HttpClient client = HttpClient.newHttpClient()) {
      HttpResponse<String> response =
          client.send(
              HttpRequest.newBuilder(endpoint("/api/v1/health")).GET().build(),
              HttpResponse.BodyHandlers.ofString());

      assertEquals(200, response.statusCode());
      assertEquals("{\"status\":\"UP\"}", response.body());
      assertTrue(response.headers().firstValue("content-type").orElse("").contains("json"));
    }
  }

  @Test
  void healthDoesNotAcceptMutations() throws Exception {
    try (HttpClient client = HttpClient.newHttpClient()) {
      HttpResponse<String> response =
          client.send(
              HttpRequest.newBuilder(endpoint("/api/v1/health"))
                  .POST(HttpRequest.BodyPublishers.noBody())
                  .build(),
              HttpResponse.BodyHandlers.ofString());
      assertEquals(405, response.statusCode());
    }
  }

  private URI endpoint(String path) {
    return URI.create("http://127.0.0.1:" + port + path);
  }

  @Test
  void errorsCarryRequestIdsAndNeverExposePrivateValues() throws Exception {
    try (HttpClient client = HttpClient.newHttpClient()) {
      for (String route : new String[] {"conflict", "unexpected"}) {
        HttpResponse<String> response =
            client.send(
                HttpRequest.newBuilder(endpoint("/api/v1/test-only/" + route))
                    .header("X-Request-ID", "safe-request-123")
                    .GET()
                    .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(route.equals("conflict") ? 409 : 500, response.statusCode());
        assertEquals(
            "safe-request-123", response.headers().firstValue("X-Request-ID").orElseThrow());
        assertTrue(response.body().contains("\"requestId\":\"safe-request-123\""));
        assertTrue(response.body().contains("\"timestamp\":"));
        assertFalse(response.body().contains("SYNTHETIC_PRIVATE_ID"));
        assertFalse(response.body().contains("IllegalStateException"));
      }
    }
  }

  @Test
  void malformedAndInvalidRequestsUseTheSameSafeEnvelope() throws Exception {
    try (HttpClient client = HttpClient.newHttpClient()) {
      for (String body : new String[] {"{\"value\":\"\"}", "{\"value\": SYNTHETIC_PRIVATE_ID}"}) {
        HttpResponse<String> response =
            client.send(
                HttpRequest.newBuilder(endpoint("/api/v1/test-only/validate"))
                    .header("Content-Type", "application/json")
                    .header("X-Request-ID", "bad request id")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(400, response.statusCode());
        UUID.fromString(response.headers().firstValue("X-Request-ID").orElseThrow());
        assertTrue(response.body().contains("VALIDATION_ERROR"));
        assertFalse(response.body().contains("SYNTHETIC_PRIVATE_ID"));
        assertFalse(response.body().contains("bad request id"));
      }
    }
  }
}
