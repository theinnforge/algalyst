package com.algalyst.business;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
final class IdentityClient {
  @JsonIgnoreProperties(ignoreUnknown = true)
  private record Profile(UUID id) {}

  private final RestClient identity;
  private final String prefix;

  IdentityClient(
      @Value("${IDENTITY_URL:http://127.0.0.1:8080}") URI base,
      @Value("${AUTH_COOKIE_SECURE:true}") boolean secure) {
    if (base.getHost() == null
        || base.getUserInfo() != null
        || !("https".equals(base.getScheme())
            || ("http".equals(base.getScheme()) && "127.0.0.1".equals(base.getHost())))) {
      throw new IllegalArgumentException("Identity requires HTTPS or loopback HTTP");
    }
    prefix = (secure ? "__Host-" : "") + "algalyst-";
    var http =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    var factory = new JdkClientHttpRequestFactory(http);
    factory.setReadTimeout(Duration.ofSeconds(3));
    identity = RestClient.builder().baseUrl(base).requestFactory(factory).build();
  }

  UUID authorize(HttpServletRequest request, UUID ownerId) {
    String access = cookie(request, prefix + "access");
    if (access == null || !access.matches("[A-Za-z0-9_-]{43}")) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    RestClient.RequestHeadersSpec<?> call;
    String path = "/api/v1/me/platform-access";
    if (ownerId == null) {
      call = identity.get().uri(path);
    } else {
      String csrf = cookie(request, prefix + "csrf");
      String token = request.getHeader("X-CSRF-TOKEN");
      if (csrf == null || !csrf.matches("[a-fA-F0-9-]{36}") || !csrf.equals(token)) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
      }
      call =
          identity
              .post()
              .uri(path)
              .cookie(prefix + "csrf", csrf)
              .header("X-CSRF-TOKEN", token)
              .body(Map.of("ownerId", ownerId));
    }
    try {
      var result = call.cookie(prefix + "access", access).retrieve().toEntity(Profile.class);
      Profile profile = result.getBody();
      if (result.getStatusCode().value() == 200 && profile != null && profile.id() != null)
        return profile.id();
    } catch (HttpClientErrorException rejection) {
      int status = rejection.getStatusCode().value();
      if (status == 401 || status == 403 || (status == 404 && ownerId != null)) {
        throw new ResponseStatusException(rejection.getStatusCode());
      }
    } catch (RestClientException unavailable) {
      throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
    }
    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
  }

  private static String cookie(HttpServletRequest request, String name) {
    if (request.getCookies() != null) {
      for (Cookie cookie : request.getCookies()) {
        if (name.equals(cookie.getName())) return cookie.getValue();
      }
    }
    return null;
  }
}
