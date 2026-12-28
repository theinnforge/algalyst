package com.algalyst.foundation;

import java.util.Objects;
import java.util.UUID;

/** Ownership supplied by an authorized application operation, never trusted from client headers. */
public record Scope(UUID businessId, UUID propertyId) {
  public Scope {
    if (businessId == null && propertyId != null) {
      throw new IllegalArgumentException("A property requires business ownership");
    }
  }

  public static Scope global() {
    return new Scope(null, null);
  }

  public static Scope business(UUID businessId) {
    return new Scope(Objects.requireNonNull(businessId), null);
  }
}
