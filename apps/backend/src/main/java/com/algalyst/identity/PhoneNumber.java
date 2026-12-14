package com.algalyst.identity;

/** E.164 canonical form; an unprefixed ten-digit Indian number defaults to +91. */
public final class PhoneNumber {
  private PhoneNumber() {}

  public static String normalize(String input) {
    if (input == null || input.length() > 40 || !input.matches("[+0-9() .-]+")) {
      throw new IllegalArgumentException("Invalid phone number");
    }
    String phone = input.replaceAll("[() .-]", "");
    if (phone.startsWith("00")) {
      phone = "+" + phone.substring(2);
    } else if (phone.matches("[6-9][0-9]{9}")) {
      phone = "+91" + phone;
    }
    if (!phone.matches("\\+[1-9][0-9]{7,14}")) {
      throw new IllegalArgumentException("Invalid phone number");
    }
    return phone;
  }
}
