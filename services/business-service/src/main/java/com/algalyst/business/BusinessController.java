package com.algalyst.business;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BusinessController {
  private final IdentityClient identity;
  private final Onboarding onboarding;

  BusinessController(IdentityClient identity, Onboarding onboarding) {
    this.identity = identity;
    this.onboarding = onboarding;
  }

  @PostMapping("/api/v1/platform/businesses")
  @ResponseStatus(HttpStatus.CREATED)
  Onboarding.Summary create(
      @Valid @RequestBody Onboarding.Input input,
      @RequestHeader("Idempotency-Key") UUID key,
      HttpServletRequest request) {
    var actor = identity.authorize(request, input.ownerId());
    return onboarding.create(actor, key, (String) request.getAttribute("requestId"), input);
  }

  @GetMapping("/api/v1/platform/businesses/{id}")
  Onboarding.Summary get(@PathVariable UUID id, HttpServletRequest request) {
    identity.authorize(request, null);
    return onboarding.get(id);
  }
}
