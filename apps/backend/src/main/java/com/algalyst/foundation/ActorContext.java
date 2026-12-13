package com.algalyst.foundation;

import java.util.Objects;
import java.util.UUID;

public record ActorContext(Scope scope, UUID actorId, String requestId) {
  public ActorContext {
    Objects.requireNonNull(scope);
    Objects.requireNonNull(actorId);
    if (requestId == null || !requestId.matches("[A-Za-z0-9._-]{1,64}")) {
      throw new IllegalArgumentException("Invalid request ID");
    }
  }
}
