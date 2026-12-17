package com.algalyst.identity;

import com.algalyst.foundation.api.RequestIds;
import com.algalyst.identity.AuthData.Client;
import com.algalyst.identity.AuthData.Grant;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;

@Component
public class SessionCookies {
  private final AuthSettings settings;
  private final AuthSecrets secrets;
  private final Clock clock;
  private final CookieCsrfTokenRepository csrf;

  public SessionCookies(
      AuthSettings settings, AuthSecrets secrets, Clock clock, CookieCsrfTokenRepository csrf) {
    this.settings = settings;
    this.secrets = secrets;
    this.clock = clock;
    this.csrf = csrf;
  }

  public Client client(HttpServletRequest request, HttpServletResponse response) {
    String device = read(request, "device");
    if (!AuthSecrets.validToken(device)) {
      device = secrets.token();
      set(response, "device", device, Duration.ofDays(30));
    }
    return new Client(
        request.getRemoteAddr(), device, (String) request.getAttribute(RequestIds.ATTRIBUTE));
  }

  public String read(HttpServletRequest request, String purpose) {
    if (request.getCookies() != null) {
      for (Cookie cookie : request.getCookies()) {
        if (cookie.getName().equals(settings.cookie(purpose))) {
          return cookie.getValue();
        }
      }
    }
    return null;
  }

  public void issue(Grant grant, HttpServletRequest request, HttpServletResponse response) {
    set(
        response,
        "access",
        grant.accessToken(),
        Duration.ofMillis(Math.max(0, grant.accessExpiresAt() - clock.millis())));
    set(
        response,
        "refresh",
        grant.refreshToken(),
        Duration.ofMillis(Math.max(0, grant.expiresAt() - clock.millis())));
    csrf.saveToken(null, request, response);
  }

  public void clear(HttpServletRequest request, HttpServletResponse response) {
    set(response, "access", "", Duration.ZERO);
    set(response, "refresh", "", Duration.ZERO);
    csrf.saveToken(null, request, response);
  }

  private void set(HttpServletResponse response, String purpose, String value, Duration age) {
    response.addHeader(
        HttpHeaders.SET_COOKIE,
        ResponseCookie.from(settings.cookie(purpose), value)
            .httpOnly(true)
            .secure(settings.secure())
            .sameSite("Strict")
            .path("/")
            .maxAge(age)
            .build()
            .toString());
  }
}
