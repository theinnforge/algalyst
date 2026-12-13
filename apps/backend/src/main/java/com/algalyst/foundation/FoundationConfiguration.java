package com.algalyst.foundation;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class FoundationConfiguration {
  public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
