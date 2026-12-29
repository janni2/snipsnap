package org.snipsnap.config;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipEvent;
import org.snipsnap.container.ComponentConfiguration;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipTestSupport;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ConfigurationManagerTest extends SnipTestSupport {
  @Test
  public void testAChangedConfigurationIsLoaded() {
    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(ComponentConfiguration.class)) {
      Configuration config = ConfigurationProxy.newInstance();
      context.getBean(ConfigurationManager.class).set(config);
      Snip snip = SnipFactory.createSnip(Configuration.SNIPSNAP_CONFIG, "app.name=Changed");
      context.publishEvent(new SnipEvent(SnipEvent.Type.CREATED, snip));
      assertEquals("SnipSnap", config.getName());
      context.publishEvent(new SnipEvent(SnipEvent.Type.CHANGED, snip));
      assertEquals("Changed", config.getName());
    }
  }

  @Test
  public void testComponentsUseTheSettingsOfTheRequest() {
    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(ComponentConfiguration.class)) {
      Configuration settings = context.getBean(Configuration.class);
      assertEquals("SnipSnap", settings.getName());
      Configuration changed = ConfigurationProxy.newInstance();
      changed.set(Configuration.APP_NAME, "Changed");
      Application.get().setConfiguration(changed);
      assertEquals("Changed", settings.getName());
    }
  }
}
