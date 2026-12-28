package com.algalyst.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.algalyst.IdentityServiceApplication;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(
    classes = {IdentityServiceApplication.class, AuthenticationHttpTest.Fixtures.class},
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "algalyst.scheduling.enabled=false")
@ActiveProfiles("authentication-test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ExtendWith(OutputCaptureExtension.class)
class AuthenticationHttpTest {
  private static final String SCHEMA = "p04_http_" + UUID.randomUUID().toString().replace("-", "");
  private static final String BASE =
      System.getenv()
          .getOrDefault("P03_TEST_DATABASE_URL", "jdbc:postgresql://127.0.0.1:5432/algalyst_dev");
  @LocalServerPort private int port;
  @Autowired private MutableClock clock;
  @Autowired private ApplicationContext application;

  @TestConfiguration(proxyBeanMethods = false)
  static class Fixtures {
    @Bean
    @Primary
    MutableClock authTestClock() {
      return new MutableClock();
    }

    @Bean
    @Primary
    AuthSecrets authTestSecrets() {
      return new AuthSecrets(IdentityDatabaseTest.TEST_SECRET, true);
    }

    @Bean
    @Primary
    OtpDelivery authTestDelivery() {
      return (phone, code, channel) -> {};
    }
  }

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry properties) {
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
    properties.add("algalyst.auth.delivery", () -> "disabled");
    properties.add("algalyst.auth.cookie-secure", () -> "true");
  }

  @BeforeEach
  void resetFixtures() {
    assertTrue(
        application.getBeansOfType(ScheduledAnnotationBeanPostProcessor.class).isEmpty(),
        "Fixture reset requires disabled background scheduling");
    clock.reset();
    owner()
        .execute(
            "TRUNCATE users, sessions, session_refresh_tokens, otp_challenges, auth_rate_limits, audit_events, record_versions, archive_records CASCADE");
  }

  private static JdbcTemplate owner() {
    return new JdbcTemplate(
        new DriverManagerDataSource(
            BASE + (BASE.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA,
            "algalyst_migrator",
            "synthetic-local-migrator"));
  }

  @AfterAll
  static void discard() {
    owner().execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
  }

  private final class Browser implements AutoCloseable {
    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, String> cookies = new LinkedHashMap<>();

    HttpResponse<String> send(String method, String path, String body, boolean csrf)
        throws Exception {
      String token = csrf ? field(send("GET", "/auth/csrf", null, false).body(), "token") : null;
      var request =
          HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
      request.header("X-Request-ID", "http-auth-test");
      if (!cookies.isEmpty()) {
        request.header(
            "Cookie",
            cookies.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(java.util.stream.Collectors.joining("; ")));
      }
      if (token != null) {
        request.header("X-CSRF-TOKEN", token);
      }
      if (body != null) {
        request.header("Content-Type", "application/json");
      }
      request.method(
          method,
          body == null
              ? HttpRequest.BodyPublishers.noBody()
              : HttpRequest.BodyPublishers.ofString(body));
      var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
      for (String header : response.headers().allValues("set-cookie")) {
        String entry = header.split(";", 2)[0];
        int split = entry.indexOf('=');
        if (header.contains("Max-Age=0")) {
          cookies.remove(entry.substring(0, split));
        } else {
          cookies.put(entry.substring(0, split), entry.substring(split + 1));
        }
      }
      return response;
    }

    HttpResponse<String> login(String phone) throws Exception {
      var requested = send("POST", "/auth/request", "{\"phone\":\"" + phone + "\"}", true);
      assertEquals(200, requested.statusCode());
      assertFalse(requested.body().contains("123456"));
      return send(
          "POST",
          "/auth/verify",
          "{\"challengeId\":\"" + field(requested.body(), "id") + "\",\"code\":\"123456\"}",
          true);
    }

    @Override
    public void close() {
      http.close();
    }
  }

  @Test
  void cooldownAndHourlyLimitReturnDistinctCodesAndRetryDelays() throws Exception {
    try (Browser browser = new Browser()) {
      String body = "{\"phone\":\"+12025550123\",\"channel\":\"SMS\"}";
      assertEquals(200, browser.send("POST", "/auth/request", body, true).statusCode());
      HttpResponse<String> cooldown = browser.send("POST", "/auth/request", body, true);
      assertEquals(429, cooldown.statusCode());
      assertEquals("OTP_COOLDOWN", field(cooldown.body(), "code"));
      assertEquals("60", cooldown.headers().firstValue("Retry-After").orElseThrow());
      for (int i = 0; i < 4; i++) {
        clock.advance(java.time.Duration.ofSeconds(61));
        assertEquals(200, browser.send("POST", "/auth/request", body, true).statusCode());
      }
      clock.advance(java.time.Duration.ofSeconds(61));
      HttpResponse<String> limited = browser.send("POST", "/auth/request", body, true);
      assertEquals(429, limited.statusCode());
      assertEquals("PHONE_RATE_LIMITED", field(limited.body(), "code"));
      assertTrue(Long.parseLong(limited.headers().firstValue("Retry-After").orElseThrow()) > 60);
      assertEquals(
          200,
          browser.send("POST", "/auth/request", "{\"phone\":\"+12025550124\"}", true).statusCode());
    }
  }

  @Test
  void cookiesCsrfLogoutAndPrivateResponsesAreEnforced(CapturedOutput output) throws Exception {
    try (Browser browser = new Browser()) {
      var anonymous = browser.send("GET", "/me", null, false);
      assertEquals(401, anonymous.statusCode());
      assertTrue(anonymous.body().contains("http-auth-test"));
      assertFalse(anonymous.headers().firstValue("www-authenticate").isPresent());
      assertEquals(
          403,
          browser
              .send("POST", "/auth/request", "{\"phone\":\"+12025550123\"}", false)
              .statusCode());
      var loggedIn = browser.login("+12025550123");
      assertEquals(403, browser.send("GET", "/me/platform-access", null, false).statusCode());
      assertEquals(200, loggedIn.statusCode());
      String access = browser.cookies.get("__Host-algalyst-access");
      String refresh = browser.cookies.get("__Host-algalyst-refresh");
      assertTrue(AuthSecrets.validToken(access));
      assertTrue(AuthSecrets.validToken(refresh));
      for (String header : loggedIn.headers().allValues("set-cookie")) {
        if (header.startsWith("__Host-algalyst-access=")
            || header.startsWith("__Host-algalyst-refresh=")) {
          assertTrue(header.contains("HttpOnly"));
          assertTrue(header.contains("Secure"));
          assertTrue(header.contains("SameSite=Strict"));
          assertTrue(header.contains("Path=/"));
          assertFalse(header.contains("Domain="));
        }
      }
      assertFalse(loggedIn.body().contains(access));
      assertFalse(loggedIn.body().contains(refresh));
      assertFalse(loggedIn.body().contains("123456"));
      assertEquals(200, browser.send("GET", "/me", null, false).statusCode());
      assertEquals(403, browser.send("POST", "/auth/logout", null, false).statusCode());
      assertEquals(204, browser.send("POST", "/auth/logout", null, true).statusCode());
      assertEquals(401, browser.send("GET", "/me", null, false).statusCode());
      assertFalse(output.getAll().contains(access));
      assertFalse(output.getAll().contains(refresh));
      assertFalse(output.getAll().contains("Using generated security password"));
    }
  }

  @Test
  void samePhoneCanSignInAgainAfterLogoutAndCooldown() throws Exception {
    try (Browser browser = new Browser()) {
      HttpResponse<String> first = browser.login("+12025550123");
      assertEquals(200, first.statusCode());
      String userId = field(first.body(), "id");
      String oldAccess = browser.cookies.get("__Host-algalyst-access");
      assertEquals(204, browser.send("POST", "/auth/logout", null, true).statusCode());
      assertEquals(401, browser.send("GET", "/me", null, false).statusCode());
      HttpResponse<String> immediate =
          browser.send("POST", "/auth/request", "{\"phone\":\"+12025550123\"}", true);
      assertEquals(429, immediate.statusCode());
      assertEquals("OTP_COOLDOWN", field(immediate.body(), "code"));
      clock.advance(java.time.Duration.ofSeconds(60));
      HttpResponse<String> second = browser.login("+12025550123");
      assertEquals(200, second.statusCode());
      assertEquals(userId, field(second.body(), "id"));
      assertNotEquals(oldAccess, browser.cookies.get("__Host-algalyst-access"));
      assertEquals(200, browser.send("GET", "/me", null, false).statusCode());
    }
  }

  @Test
  void refreshExpiryAndSessionOwnershipWorkThroughTheFilterChain() throws Exception {
    try (Browser own = new Browser();
        Browser other = new Browser()) {
      assertEquals(200, own.login("+12025550123").statusCode());
      assertEquals(200, other.login("+12025550124").statusCode());
      UUID target =
          owner()
              .queryForObject(
                  "SELECT s.id FROM sessions s JOIN users u ON u.id = s.user_id WHERE u.phone = '+12025550124'",
                  UUID.class);
      assertEquals(404, own.send("DELETE", "/me/sessions/" + target, null, true).statusCode());
      String previous = own.cookies.get("__Host-algalyst-access");
      clock.advance(java.time.Duration.ofMinutes(16));
      assertEquals(401, own.send("GET", "/me", null, false).statusCode());
      assertEquals(200, own.send("POST", "/auth/refresh", null, true).statusCode());
      assertNotEquals(previous, own.cookies.get("__Host-algalyst-access"));
      assertEquals(200, own.send("GET", "/me/sessions", null, false).statusCode());
    }
  }

  @Test
  void invalidInputsAndCodesNeverEchoRequestValues(CapturedOutput output) throws Exception {
    int logStart = output.getAll().length();
    try (Browser browser = new Browser()) {
      var forged =
          browser.send(
              "POST",
              "/auth/request",
              "{\"phone\":\"+12025550123\",\"userId\":\"SYNTHETIC_PRIVATE_INPUT\"}",
              true);
      assertEquals(400, forged.statusCode());
      var invalid =
          browser.send("POST", "/auth/request", "{\"phone\":\"SYNTHETIC_PRIVATE_INPUT\"}", true);
      assertEquals(400, invalid.statusCode());
      assertFalse(invalid.body().contains("SYNTHETIC_PRIVATE_INPUT"));
      var requested = browser.send("POST", "/auth/request", "{\"phone\":\"+12025550123\"}", true);
      var wrong =
          browser.send(
              "POST",
              "/auth/verify",
              "{\"challengeId\":\"" + field(requested.body(), "id") + "\",\"code\":\"987654\"}",
              true);
      assertEquals(401, wrong.statusCode());
      assertFalse(wrong.body().contains("987654"));
      String requestLogs = output.getAll().substring(logStart);
      assertFalse(requestLogs.contains("987654"));
      assertFalse(requestLogs.contains("SYNTHETIC_PRIVATE_INPUT"));
    }
  }

  private static String field(String json, String name) {
    var match = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
    if (!match.find()) {
      throw new IllegalStateException("Expected response field missing");
    }
    return match.group(1);
  }
}
