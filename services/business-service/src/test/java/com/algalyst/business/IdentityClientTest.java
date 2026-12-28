package com.algalyst.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.Cookie;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class IdentityClientTest {
  private final HttpServer server;
  private final IdentityClient client;
  private final String access = "a".repeat(43);

  IdentityClientTest() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.start();
    client =
        new IdentityClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()), true);
  }

  private MockHttpServletRequest request(String value) {
    var request = new MockHttpServletRequest();
    request.setCookies(new Cookie("__Host-algalyst-access", value));
    return request;
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void readsOnlyStableIdAndForwardsOnlyAccessCookie() {
    var id = UUID.randomUUID();
    var cookie = new AtomicReference<String>();
    server.createContext(
        "/api/v1/me/platform-access",
        exchange -> {
          cookie.set(exchange.getRequestHeaders().getFirst("Cookie"));
          var body =
              ("{\"id\":\"" + id + "\",\"phone\":\"fixture\",\"version\":1}")
                  .getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          try (var output = exchange.getResponseBody()) {
            output.write(body);
          }
        });
    assertEquals(id, client.authorize(request(access), null));
    assertEquals("__Host-algalyst-access=" + access, cookie.get());
  }

  @Test
  void failsClosedOnInvalidSessionAndProviderFailure() {
    server.createContext(
        "/api/v1/me/platform-access",
        exchange -> {
          exchange.sendResponseHeaders(401, -1);
          exchange.close();
        });
    assertEquals(
        401,
        assertThrows(ResponseStatusException.class, () -> client.authorize(request(access), null))
            .getStatusCode()
            .value());
    server.removeContext("/api/v1/me/platform-access");
    assertEquals(
        503,
        assertThrows(ResponseStatusException.class, () -> client.authorize(request(access), null))
            .getStatusCode()
            .value());
    assertEquals(
        401,
        assertThrows(
                ResponseStatusException.class,
                () -> client.authorize(request(access + "; other=value"), null))
            .getStatusCode()
            .value());
  }

  @Test
  void ownerValidationRequiresCsrfAndHonorsPlatformDenial() {
    var request = request(access);
    var owner = UUID.randomUUID();
    assertEquals(
        403,
        assertThrows(ResponseStatusException.class, () -> client.authorize(request, owner))
            .getStatusCode()
            .value());
    String csrf = UUID.randomUUID().toString();
    request.setCookies(
        new Cookie("__Host-algalyst-access", access),
        new Cookie("__Host-algalyst-csrf", csrf),
        new Cookie("__Host-algalyst-refresh", "never-forward"));
    request.addHeader("X-CSRF-TOKEN", csrf);
    var sent = new AtomicReference<String>();
    server.createContext(
        "/api/v1/me/platform-access",
        exchange -> {
          var headers = exchange.getRequestHeaders();
          sent.set(
              exchange.getRequestMethod()
                  + " "
                  + headers.getFirst("X-CSRF-TOKEN")
                  + " "
                  + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          exchange.sendResponseHeaders(
              headers.getFirst("Cookie").contains("refresh") ? 500 : 403, -1);
          exchange.close();
        });
    assertEquals(
        403,
        assertThrows(ResponseStatusException.class, () -> client.authorize(request, owner))
            .getStatusCode()
            .value());
    assertEquals("POST " + csrf + " {\"ownerId\":\"" + owner + "\"}", sent.get());
  }
}
