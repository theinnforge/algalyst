package com.algalyst.identity;

import com.algalyst.foundation.api.ApiFailure;
import java.io.Serial;

public final class AuthFailure extends ApiFailure {
  @Serial private static final long serialVersionUID = 1L;

  private final long retryAfterSeconds;

  private AuthFailure(int status, String code, String message) {
    this(status, code, message, 0);
  }

  private AuthFailure(int status, String code, String message, long retryAfterSeconds) {
    super(status, code, message);
    this.retryAfterSeconds = retryAfterSeconds;
  }

  @Override
  public long retryAfterSeconds() {
    return retryAfterSeconds;
  }

  public static AuthFailure invalidCode() {
    return new AuthFailure(401, "INVALID_CODE", "The code is invalid or expired.");
  }

  public static AuthFailure forbidden() {
    return new AuthFailure(403, "FORBIDDEN", "Platform access required.");
  }

  public static AuthFailure unauthorized() {
    return new AuthFailure(401, "AUTH_REQUIRED", "Please sign in to continue.");
  }

  public static AuthFailure limited(long seconds, boolean phoneOnly) {
    return new AuthFailure(
        429,
        phoneOnly ? "PHONE_RATE_LIMITED" : "RATE_LIMITED",
        phoneOnly
            ? "Too many attempts for this number."
            : "Too many attempts. Please try again later.",
        seconds);
  }

  public static AuthFailure cooldown(long seconds) {
    return new AuthFailure(
        429, "OTP_COOLDOWN", "Please wait before requesting another code.", seconds);
  }

  public static AuthFailure unavailable() {
    return new AuthFailure(
        503, "DELIVERY_UNAVAILABLE", "The code could not be delivered. Please try again later.");
  }

  public static AuthFailure phoneConflict() {
    return new AuthFailure(
        409, "PHONE_CHANGE_CONFLICT", "The phone change could not be completed.");
  }

  public static AuthFailure recentLogin() {
    return new AuthFailure(
        401, "RECENT_LOGIN_REQUIRED", "Sign in again before changing your phone.");
  }
}
