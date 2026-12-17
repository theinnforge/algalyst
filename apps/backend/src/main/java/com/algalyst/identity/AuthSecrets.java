package com.algalyst.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AuthSecrets {
  private final SecureRandom random = new SecureRandom();
  private final byte[] key;
  private final boolean local;

  @Autowired
  public AuthSecrets(AuthSettings settings) {
    local = settings.local();
    key =
        settings.secret().isEmpty()
            ? random.generateSeed(32)
            : Base64.getDecoder().decode(settings.secret());
    if (key.length < 32) {
      throw new IllegalArgumentException("Authentication secret must contain 32 bytes");
    }
  }

  public AuthSecrets(byte[] key, boolean local) {
    if (key.length < 32) {
      throw new IllegalArgumentException("Authentication secret must contain 32 bytes");
    }
    this.key = key.clone();
    this.local = local;
  }

  public String otp() {
    return local ? "123456" : String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
  }

  public String token() {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  public String keyed(String value) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(key, "HmacSHA256"));
      return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException("HMAC unavailable", exception);
    }
  }

  public long lockKey(String phone) {
    return ByteBuffer.wrap(HexFormat.of().parseHex(keyed("phone-lock:" + phone))).getLong();
  }

  public static boolean validToken(String token) {
    return token != null && token.matches("[A-Za-z0-9_-]{43}");
  }

  public static String hash(String value) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException("SHA-256 unavailable", exception);
    }
  }

  public boolean matches(String expected, String value) {
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.US_ASCII),
        keyed(value).getBytes(StandardCharsets.US_ASCII));
  }
}
