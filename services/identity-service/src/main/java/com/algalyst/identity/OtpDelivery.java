package com.algalyst.identity;

import com.algalyst.identity.AuthData.Channel;
import java.io.Serial;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Provider boundary. Implementations must never log their phone/code arguments. */
public interface OtpDelivery {
  void send(String phone, String code, Channel channel);

  final class Unavailable extends RuntimeException {
    @Serial private static final long serialVersionUID = 1L;

    public Unavailable() {
      super("OTP delivery unavailable");
    }
  }

  @Component
  class LocalOrDisabled implements OtpDelivery {
    public static final Set<String> FIXTURES =
        Set.of("+12025550123", "+12025550124", "+12025550125");
    private final AuthSettings settings;

    public LocalOrDisabled(AuthSettings settings) {
      this.settings = settings;
    }

    @Override
    public void send(String phone, String code, Channel channel) {
      if (!settings.local() || !FIXTURES.contains(phone)) {
        throw new Unavailable();
      }
      // Local fixtures use the documented deterministic code. No external messages or logs.
    }
  }
}
