package com.algalyst.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.algalyst.foundation.api.PageRequest;
import com.algalyst.foundation.api.PageResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FoundationTest {
  @Test
  void moneyIsExactAndOverflowIsRejected() {
    assertEquals(30, new Money(10).plus(new Money(20)).paise());
    assertThrows(ArithmeticException.class, () -> new Money(Long.MAX_VALUE).plus(new Money(1)));
  }

  @Test
  void kolkataScheduleUsesLocalDateRatherThanUtcDate() {
    Instant instant = Instant.parse("2026-12-13T20:00:00Z");
    assertEquals(
        "2026-12-14",
        instant.atZone(FoundationConfiguration.BUSINESS_ZONE).toLocalDate().toString());
    assertEquals(instant, Instant.ofEpochMilli(instant.toEpochMilli()));
  }

  @Test
  void pagesAreBoundedAndOffsetsCannotOverflowInt() {
    assertThrows(IllegalArgumentException.class, () -> new PageRequest(-1, 20));
    assertThrows(IllegalArgumentException.class, () -> new PageRequest(0, 101));
    assertThrows(IllegalArgumentException.class, () -> new PageRequest(0, 0));
    assertEquals(214748364700L, new PageRequest(Integer.MAX_VALUE, 100).offset());
    assertThrows(IllegalArgumentException.class, () -> new PageResult<>(List.of(1, 2), 0, 1, 2));
  }

  @Test
  void propertyOwnershipRequiresBusinessAndRequestContextRejectsUnsafeText() {
    Scope scope = new Scope(UUID.randomUUID(), UUID.randomUUID());
    assertThrows(IllegalArgumentException.class, () -> new Scope(null, scope.propertyId()));
    assertEquals(new Scope(null, null), Scope.global());
    assertEquals(new Scope(scope.businessId(), null), Scope.business(scope.businessId()));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ActorContext(scope, UUID.randomUUID(), "bad\nvalue"));
  }
}
