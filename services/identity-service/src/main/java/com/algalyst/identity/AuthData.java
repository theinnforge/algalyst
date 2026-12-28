package com.algalyst.identity;

import java.util.UUID;

public final class AuthData {
  private AuthData() {}

  public enum Channel {
    SMS,
    WHATSAPP
  }

  public enum Purpose {
    LOGIN,
    PHONE_CHANGE
  }

  public record Profile(UUID id, String phone, long version) {}

  public record Challenge(UUID id, long expiresAt, long retryAt) {}

  public record Principal(UUID userId, UUID sessionId, long authenticatedAt) {}

  public record SessionView(
      UUID id, boolean current, long createdAt, long lastUsedAt, long expiresAt) {}

  public record Client(String ip, String device, String requestId) {}

  public record Grant(
      Profile profile,
      String accessToken,
      String refreshToken,
      long accessExpiresAt,
      long expiresAt) {
    @Override
    public String toString() {
      return "Grant[redacted]";
    }
  }
}
