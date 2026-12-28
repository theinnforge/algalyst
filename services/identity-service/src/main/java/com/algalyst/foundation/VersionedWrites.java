package com.algalyst.foundation;

import com.algalyst.foundation.api.ApiFailure;

public final class VersionedWrites {
  private VersionedWrites() {}

  /** Call after an UPDATE constrained by ownership, entity ID, version and archive state. */
  public static void requireOne(int affectedRows) {
    if (affectedRows != 1) {
      throw ApiFailure.conflict();
    }
  }
}
