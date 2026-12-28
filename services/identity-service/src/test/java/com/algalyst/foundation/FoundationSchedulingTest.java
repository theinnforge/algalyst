package com.algalyst.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;

class FoundationSchedulingTest {
  private final ApplicationContextRunner context =
      new ApplicationContextRunner().withUserConfiguration(FoundationConfiguration.class);

  @Test
  void backgroundSchedulingIsEnabledByDefault() {
    context.run(application -> {
      assertEquals(
          1, application.getBeansOfType(ScheduledAnnotationBeanPostProcessor.class).size());
      assertEquals(1, application.getBeansOfType(Clock.class).size());
    });
  }

  @Test
  void fixtureContextsCanDisableSchedulingWithoutRemovingTheClock() {
    context
        .withPropertyValues("algalyst.scheduling.enabled=false")
        .run(application -> {
          assertTrue(
              application.getBeansOfType(ScheduledAnnotationBeanPostProcessor.class).isEmpty());
          assertEquals(1, application.getBeansOfType(Clock.class).size());
        });
  }
}
