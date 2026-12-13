package com.algalyst.foundation;

/** Signed integer paise; business operations decide whether negative amounts are permitted. */
public record Money(long paise) {
  public Money plus(Money other) {
    return new Money(Math.addExact(paise, other.paise));
  }
}
