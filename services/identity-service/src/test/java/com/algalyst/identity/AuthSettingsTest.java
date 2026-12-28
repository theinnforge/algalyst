package com.algalyst.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.algalyst.identity.AuthData.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class AuthSettingsTest {
  @Test
  void insecureCookiesAndFixedCodesCannotBeEnabledOnADeployedListener() {
    var env = new MockEnvironment();
    assertThrows(
        IllegalArgumentException.class,
        () -> new AuthSettings(env, "local-test", false, "", "127.0.0.1"));
    env.setActiveProfiles("local");
    assertThrows(
        IllegalArgumentException.class,
        () -> new AuthSettings(env, "local-test", false, "", "0.0.0.0"));
    var settings = new AuthSettings(env, "local-test", false, "", "127.0.0.1");
    var delivery = new OtpDelivery.LocalOrDisabled(settings);
    delivery.send("+12025550123", "123456", Channel.SMS);
    assertThrows(
        OtpDelivery.Unavailable.class, () -> delivery.send("+919876543210", "123456", Channel.SMS));
    assertEquals("algalyst-access", settings.cookie("access"));
  }

  @Test
  void defaultConfigurationFailsClosedAndUsesSecureHostCookies() {
    var settings = new AuthSettings(new MockEnvironment(), "disabled", true, "", "127.0.0.1");
    assertEquals("__Host-algalyst-access", settings.cookie("access"));
    assertThrows(
        OtpDelivery.Unavailable.class,
        () ->
            new OtpDelivery.LocalOrDisabled(settings).send("+12025550123", "123456", Channel.SMS));
    assertThrows(IllegalArgumentException.class, () -> new AuthSecrets(new byte[31], false));
    var secrets = new AuthSecrets(IdentityDatabaseTest.TEST_SECRET, false);
    assertTrue(secrets.otp().matches("[0-9]{6}"));
    assertTrue(AuthSecrets.validToken(secrets.token()));
  }
}
