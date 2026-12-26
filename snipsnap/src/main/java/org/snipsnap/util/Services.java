package org.snipsnap.util;

import org.radeox.util.Service;

import java.util.Iterator;

/** What META-INF/services lists, with the types that Radeox does not have. */
public final class Services {
  private Services() {
  }

  /** One object of each class. */
  @SuppressWarnings("unchecked")
  public static <T> Iterator<T> providers(Class<T> service) {
    return Service.providers(service);
  }

  @SuppressWarnings("unchecked")
  public static <T> Iterator<Class<? extends T>> providerClasses(Class<T> service) {
    return Service.providerClasses(service);
  }

  /** The lines as they are, they do not have to be names of classes. */
  @SuppressWarnings("unchecked")
  public static Iterator<String> providerNames(Class<?> service) {
    return Service.providerNames(service);
  }
}
