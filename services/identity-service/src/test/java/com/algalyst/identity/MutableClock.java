package com.algalyst.identity;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

public class MutableClock extends Clock {
  private final AtomicReference<Instant> value =
      new AtomicReference<>(Instant.parse("2026-12-13T12:00:00Z"));

  public void advance(Duration duration) {
    value.updateAndGet(now -> now.plus(duration));
  }

  public void reset() {
    value.set(Instant.parse("2026-12-13T12:00:00Z"));
  }

  @Override
  public ZoneId getZone() {
    return ZoneOffset.UTC;
  }

  @Override
  public Clock withZone(ZoneId zone) {
    return Clock.fixed(instant(), zone);
  }

  @Override
  public Instant instant() {
    return value.get();
  }
}
