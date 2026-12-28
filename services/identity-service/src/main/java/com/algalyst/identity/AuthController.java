package com.algalyst.identity;

import com.algalyst.foundation.api.PageRequest;
import com.algalyst.foundation.api.PageResult;
import com.algalyst.identity.AuthData.Challenge;
import com.algalyst.identity.AuthData.Channel;
import com.algalyst.identity.AuthData.Principal;
import com.algalyst.identity.AuthData.Profile;
import com.algalyst.identity.AuthData.SessionView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
  public record Request(@NotBlank @Size(max = 40) String phone, Channel channel) {
    public Request {
      channel = channel == null ? Channel.SMS : channel;
    }
  }

  public record Verify(
      @NotNull UUID challengeId, @NotNull @Pattern(regexp = "[0-9]{6}") String code) {}

  public record CsrfResponse(String headerName, String token) {}

  private final IdentityService identity;
  private final Sessions sessions;
  private final SessionCookies cookies;

  public AuthController(IdentityService identity, Sessions sessions, SessionCookies cookies) {
    this.identity = identity;
    this.sessions = sessions;
    this.cookies = cookies;
  }

  @GetMapping("/api/v1/auth/csrf")
  CsrfResponse csrf(CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
    cookies.client(request, response);
    return new CsrfResponse(token.getHeaderName(), token.getToken());
  }

  @PostMapping("/api/v1/auth/request")
  Challenge request(
      @Valid @RequestBody Request input, HttpServletRequest request, HttpServletResponse response) {
    return identity.request(
        input.phone(), input.channel(), cookies.client(request, response), null);
  }

  @PostMapping("/api/v1/auth/verify")
  Profile verify(
      @Valid @RequestBody Verify input, HttpServletRequest request, HttpServletResponse response) {
    var grant =
        identity.verify(input.challengeId(), input.code(), cookies.client(request, response), null);
    cookies.issue(grant, request, response);
    return grant.profile();
  }

  @PostMapping("/api/v1/auth/refresh")
  Profile refresh(HttpServletRequest request, HttpServletResponse response) {
    var grant =
        sessions.refresh(cookies.read(request, "refresh"), cookies.client(request, response));
    cookies.issue(grant, request, response);
    return grant.profile();
  }

  @PostMapping("/api/v1/auth/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void logout(
      Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
    Principal principal = principal(authentication);
    sessions.revoke(
        principal, principal.sessionId(), cookies.client(request, response).requestId());
    cookies.clear(request, response);
  }

  @GetMapping("/api/v1/me")
  Profile me(Authentication authentication) {
    return sessions.profile(principal(authentication).userId());
  }

  @GetMapping("/api/v1/me/sessions")
  PageResult<SessionView> sessions(
      Authentication authentication,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return sessions.list(principal(authentication), new PageRequest(page, size));
  }

  @DeleteMapping("/api/v1/me/sessions/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void revoke(
      Authentication authentication,
      @PathVariable UUID id,
      HttpServletRequest request,
      HttpServletResponse response) {
    Principal principal = principal(authentication);
    sessions.revoke(principal, id, cookies.client(request, response).requestId());
    if (principal.sessionId().equals(id)) {
      cookies.clear(request, response);
    }
  }

  @PostMapping("/api/v1/me/phone/request")
  Challenge requestPhone(
      Authentication authentication,
      @Valid @RequestBody Request input,
      HttpServletRequest request,
      HttpServletResponse response) {
    return identity.request(
        input.phone(),
        input.channel(),
        cookies.client(request, response),
        principal(authentication));
  }

  @PostMapping("/api/v1/me/phone/verify")
  Profile verifyPhone(
      Authentication authentication,
      @Valid @RequestBody Verify input,
      HttpServletRequest request,
      HttpServletResponse response) {
    var grant =
        identity.verify(
            input.challengeId(),
            input.code(),
            cookies.client(request, response),
            principal(authentication));
    cookies.issue(grant, request, response);
    return grant.profile();
  }

  private Principal principal(Authentication authentication) {
    if (authentication == null || !(authentication.getPrincipal() instanceof Principal value)) {
      throw AuthFailure.unauthorized();
    }
    return value;
  }
}
