package org.snipsnap.net;

import org.junit.jupiter.api.Test;
import org.snipsnap.render.macro.Macro;
import org.snipsnap.container.Service;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.container.ComponentConfiguration;
import org.snipsnap.feeder.Feeder;
import org.snipsnap.net.admin.ConfigureServlet;
import org.snipsnap.render.macro.list.ListFormatter;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.ResolvableType;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Servlets, macros and feeders are created with the first request, this finds constructors which cannot be used before that. */
public class ConstructorTest {
  @Test
  public void testEverythingGetsWhatItAsksFor() {
    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(ComponentConfiguration.class)) {
      List<Class<?>> types = new ArrayList<>(ConfigureServlet.HANDLERS);
      WebConfiguration.addServlets((servlet, patterns) -> types.add(servlet));
      for (Class<?> service : List.of(Macro.class, ListFormatter.class, Feeder.class)) {
        types.addAll(Service.providerClasses(service));
      }
      List<String> missing = new ArrayList<>();
      for (Class<?> type : types) {
        Constructor<?>[] constructors = type.getConstructors();
        assertEquals(1, constructors.length, type.getName());
        for (int i = 0; i < constructors[0].getParameterCount(); i++) {
          ResolvableType parameter = ResolvableType.forConstructorParameter(constructors[0], i);
          Class<?> component = parameter.hasGenerics() ? parameter.getGeneric(0).toClass() : parameter.toClass();
          int count = context.getBeanNamesForType(component).length;
          boolean many = List.class == parameter.toClass();
          if (!component.isInstance(context.getBeanFactory()) && (many ? count == 0 : count != 1)) {
            missing.add(type.getName() + ": " + component.getName() + ", found " + count);
          }
        }
      }
      assertEquals(List.of(), missing);
    }
  }

  @Test
  public void testNothingIsCreatedBeforeTheInstallation() {
    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(ComponentConfiguration.class)) {
      ConfigurableListableBeanFactory factory = context.getBeanFactory();
      Arrays.stream(factory.getBeanDefinitionNames())
        .filter(name -> !name.startsWith("org.springframework.") && !name.contains("ComponentConfiguration"))
        .forEach(name -> assertFalse(factory.containsSingleton(name), name));
      assertThrows(BeanCreationException.class, () -> context.getBean(SnipSpace.class));
    }
  }
}
