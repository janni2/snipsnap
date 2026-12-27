package org.radeox.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the files in META-INF/services list: filters, macros and other parts that can be added
 * without a change of the code. The files of all JARs count, in the order of the class path.
 * Unlike java.util.ServiceLoader a class can be listed twice, MacroFilter needs that.
 *
 * @author stephan
 */
public class Service {
  private static final Logger LOG = LoggerFactory.getLogger(Service.class);

  private static final Map<Class<?>, List<Object>> instances = new ConcurrentHashMap<>();
  private static volatile Factory factory = Service::newInstance;

  /** Creates the objects, so an application can give them what their constructors ask for. */
  public interface Factory {
    <T> T create(Class<T> type) throws ReflectiveOperationException;
  }

  private Service() {
  }

  public static void setFactory(Factory factory) {
    Service.factory = factory;
  }

  /** One object of each class, always the same ones. */
  public static <T> List<T> providers(Class<T> service) {
    List<Object> loaded = instances.get(service);
    if (loaded == null) {
      // without a lock, the factory may have one of its own
      List<Object> created = create(service);
      loaded = instances.putIfAbsent(service, created);
      if (loaded == null) {
        loaded = created;
      }
    }
    return loaded.stream().map(service::cast).toList();
  }

  private static List<Object> create(Class<?> service) {
    List<Object> created = new ArrayList<>();
    for (Class<?> type : providerClasses(service)) {
      try {
        created.add(factory.create(type));
      } catch (ReflectiveOperationException | RuntimeException e) {
        LOG.warn("unable to create {}", type.getName(), e);
      }
    }
    return created;
  }

  private static <T> T newInstance(Class<T> type) throws ReflectiveOperationException {
    return type.getDeclaredConstructor().newInstance();
  }

  public static <T> List<Class<? extends T>> providerClasses(Class<T> service) {
    List<Class<? extends T>> classes = new ArrayList<>();
    for (String line : providerNames(service)) {
      int comment = line.indexOf('#');
      String name = (comment == -1 ? line : line.substring(0, comment)).trim();
      if (!name.isEmpty()) {
        try {
          classes.add(service.getClassLoader().loadClass(name).asSubclass(service));
        } catch (ClassNotFoundException | ClassCastException e) {
          LOG.warn("unable to use {} as {}", name, service.getName(), e);
        }
      }
    }
    return classes;
  }

  /** The lines as they are, they do not have to be names of classes. */
  public static List<String> providerNames(Class<?> service) {
    List<String> lines = new ArrayList<>();
    try {
      for (URL file : Collections.list(service.getClassLoader().getResources("META-INF/services/" + service.getName()))) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.openStream(), StandardCharsets.UTF_8))) {
          reader.lines().forEach(lines::add);
        }
      }
    } catch (IOException e) {
      LOG.warn("unable to read the list of {}", service.getName(), e);
    }
    return lines;
  }
}
