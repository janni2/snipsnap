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

import java.io.IOException;
import java.io.OutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.io.IOException;
import java.io.OutputStream;

import static org.junit.jupiter.api.Assertions.assertThrows;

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

  /** The page of the configuration can be edited by hand. */
  @Test
  public void testAConfigurationWithAMistakeChangesNothing() {
    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(ComponentConfiguration.class)) {
      Configuration config = ConfigurationProxy.newInstance();
      context.getBean(ConfigurationManager.class).set(config);
      Snip snip = SnipFactory.createSnip(Configuration.SNIPSNAP_CONFIG, "app.name=Changed\napp.tagline=\\u12\napp.perm.read=deny");
      context.publishEvent(new SnipEvent(SnipEvent.Type.CHANGED, snip));
      assertEquals("SnipSnap", config.getName());
    }
  }

  @Test
  public void testProblemsWithStoringAreReported() {
    OutputStream full = new OutputStream() {
      @Override
      public void write(int data) throws IOException {
        throw new IOException("disk full");
      }
    };
    Configuration config = ConfigurationProxy.newInstance();
    assertEquals("disk full", assertThrows(IOException.class, () -> config.store(full)).getMessage());
    assertEquals("disk full", assertThrows(IOException.class, () -> config.storeGlobals(full)).getMessage());
  }

  @Test
  public void testSettingsAreProperties() {
    Configuration config = ConfigurationProxy.newInstance();
    config.setMailHost("mail.example");
    assertEquals("mail.example", config.get("app.mail.host"));
    config.set("app.mail.host", "other.example");
    assertEquals("other.example", config.getMailHost());
  }
}
