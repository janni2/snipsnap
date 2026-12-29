/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
package org.snipsnap.config;

import org.snipsnap.api.config.Configuration;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Makes a {@link ConfigurationMap} usable as {@link Configuration} and {@link Globals}. Their methods either
 * exist in the map as well, or read and write a property: getMailHost() returns app.mail.host.
 */
public class ConfigurationProxy implements InvocationHandler {
  private static final Map<Method, Target> TARGETS = new HashMap<>();

  static {
    try {
      Map<String, Target> properties = new HashMap<>();
      addProperties(properties, Configuration.class, "get", "set");
      addProperties(properties, Globals.class, "getGlobal", "setGlobal");
      for (Class<?> type : new Class<?>[]{Configuration.class, Globals.class}) {
        for (Method method : type.getMethods()) {
          TARGETS.put(method, target(method, properties));
        }
      }
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("the configuration cannot be used", e);
    }
  }

  /** @param property null if the method of the map does the same as the one of the interface */
  private record Target(Method method, String property) {
  }

  private final ConfigurationMap config;

  private ConfigurationProxy(ConfigurationMap config) {
    this.config = config;
  }

  private static void addProperties(Map<String, Target> properties, Class<?> type, String getter, String setter)
    throws ReflectiveOperationException {
    Method get = ConfigurationMap.class.getMethod(getter, String.class);
    Method set = ConfigurationMap.class.getMethod(setter, String.class, String.class);
    for (Field field : type.getFields()) {
      String property = (String) field.get(null);
      properties.put("get" + camelCase(property), new Target(get, property));
      properties.put("set" + camelCase(property), new Target(set, property));
    }
  }

  private static Target target(Method method, Map<String, Target> properties) throws NoSuchMethodException {
    try {
      return new Target(ConfigurationMap.class.getMethod(method.getName(), method.getParameterTypes()), null);
    } catch (NoSuchMethodException e) {
      Target target = properties.get(method.getName());
      if (target == null || target.method().getParameterCount() != method.getParameterCount() + 1) {
        throw e;
      }
      return target;
    }
  }

  /** "app.mail.host" is "MailHost" in the name of a method. */
  private static String camelCase(String property) {
    return Arrays.stream(property.replaceFirst("^app\\.", "").split("\\."))
      .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1)).collect(Collectors.joining());
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] arguments) throws Throwable {
    Target target = TARGETS.get(method);
    try {
      if (target == null) { // toString() and the like
        return method.invoke(config, arguments);
      }
      if (target.property() == null) {
        return target.method().invoke(config, arguments);
      }
      return arguments == null
        ? target.method().invoke(config, target.property())
        : target.method().invoke(config, target.property(), arguments[0]);
    } catch (InvocationTargetException e) {
      throw e.getCause();
    }
  }

  // PROXY FACTORY HANDLING
  public static Configuration proxy = null;

  public static Configuration getInstance() {
    if (proxy == null) {
      newInstance();
    }
    return proxy;
  }

  public static Configuration newInstance() {
    return newProxyInstance(new ConfigurationMap());
  }

  public static Configuration newInstance(Configuration config) {
    return newProxyInstance(new ConfigurationMap(config));
  }

  private static Configuration newProxyInstance(ConfigurationMap config) {
    proxy = (Configuration) Proxy.newProxyInstance(config.getClass().getClassLoader(),
                                                   new Class<?>[]{Configuration.class, Globals.class},
                                                   new ConfigurationProxy(config));
    return proxy;
  }
}
