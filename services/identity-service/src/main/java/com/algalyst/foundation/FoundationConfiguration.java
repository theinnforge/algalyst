package com.algalyst.foundation;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
public class FoundationConfiguration {
  public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

  @Configuration(proxyBeanMethods = false)
  @EnableScheduling
  @ConditionalOnProperty(
      name = "algalyst.scheduling.enabled",
      havingValue = "true",
      matchIfMissing = true)
  static class SchedulingConfiguration {}

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
