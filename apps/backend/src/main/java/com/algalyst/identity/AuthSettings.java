package com.algalyst.identity;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class AuthSettings {
  private final boolean local;
  private final boolean secure;
  private final String secret;

  public AuthSettings(
      Environment environment,
      @Value("${algalyst.auth.delivery:disabled}") String delivery,
      @Value("${algalyst.auth.cookie-secure:true}") boolean secure,
      @Value("${algalyst.auth.secret:}") String secret,
      @Value("${server.address:127.0.0.1}") String address) {
    boolean localProfile = Arrays.asList(environment.getActiveProfiles()).contains("local");
    if (!delivery.equals("disabled") && !delivery.equals("local-test")) {
      throw new IllegalArgumentException("Unsupported OTP delivery configuration");
    }
    local = delivery.equals("local-test");
    if ((local || !secure) && (!localProfile || !address.equals("127.0.0.1"))) {
      throw new IllegalArgumentException(
          "Local authentication requires the local profile and loopback binding");
    }
    this.secure = secure;
    this.secret = secret;
  }

  public boolean local() {
    return local;
  }

  public boolean secure() {
    return secure;
  }

  public String secret() {
    return secret;
  }

  public String cookie(String purpose) {
    return (secure ? "__Host-" : "") + "algalyst-" + purpose;
  }
}
