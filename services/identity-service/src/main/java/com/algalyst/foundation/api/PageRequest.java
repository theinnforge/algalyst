package com.algalyst.foundation.api;

/** Zero-based, bounded pages. Each module must allowlist its sort fields. */
public record PageRequest(int page, int size) {
  public static final int DEFAULT_SIZE = 20;
  public static final int MAX_SIZE = 100;

  public PageRequest {
    if (page < 0 || size < 1 || size > MAX_SIZE) {
      throw new IllegalArgumentException("Invalid pagination");
    }
  }

  public long offset() {
    return Math.multiplyExact((long) page, size);
  }
}
