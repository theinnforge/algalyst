package com.algalyst.identity;

import com.algalyst.foundation.api.ApiFailure;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
final class PlatformAccess {
  record Actor(UUID id) {}

  record Owner(@NotNull UUID ownerId) {}

  private final Set<UUID> admins;
  private final JdbcTemplate jdbc;

  PlatformAccess(@Value("${PLATFORM_ADMIN_IDS:}") Set<UUID> admins, JdbcTemplate jdbc) {
    this.admins = admins;
    this.jdbc = jdbc;
  }

  @GetMapping("/api/v1/me/platform-access")
  Actor check(@AuthenticationPrincipal AuthData.Principal principal) {
    if (principal == null || !admins.contains(principal.userId())) {
      throw AuthFailure.forbidden();
    }
    return new Actor(principal.userId());
  }

  @PostMapping("/api/v1/me/platform-access")
  Actor validateOwner(
      @AuthenticationPrincipal AuthData.Principal principal, @Valid @RequestBody Owner owner) {
    Actor actor = check(principal);
    if (!Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS (SELECT FROM users WHERE id = ? AND status = 'ACTIVE')",
            Boolean.class,
            owner.ownerId()))) {
      throw ApiFailure.notFound();
    }
    return actor;
  }
}
