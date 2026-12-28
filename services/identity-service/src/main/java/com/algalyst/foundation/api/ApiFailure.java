package com.algalyst.foundation.api;

import java.io.Serial;

public class ApiFailure extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  private final int status;
  private final String code;

  protected ApiFailure(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public static ApiFailure conflict() {
    return new ApiFailure(409, "CONFLICT", "The operation conflicts with the current state.");
  }

  public static ApiFailure notFound() {
    return new ApiFailure(404, "NOT_FOUND", "The requested resource is unavailable.");
  }

  public long retryAfterSeconds() {
    return 0;
  }

  public int status() {
    return status;
  }

  public String code() {
    return code;
  }
}
