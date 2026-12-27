package org.snipsnap.snip.storage;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.ApplicationStorage;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.app.ApplicationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemorySnipStorageTest {
  private final List<Snip> stored = new ArrayList<>();

  @AfterEach
  void forgetWiki() {
    Application.forceGet();
  }

  @Test
  void firstSnipOfNewWikiIsListedOnce() {
    // the wiki is created while the server is running, the storage does not know it yet
    MemorySnipStorage storage = new MemorySnipStorage(fake(SnipStorage.class), new ApplicationManager(fake(ApplicationStorage.class)));
    Application.forceGet().storeObject(Application.OID, "second");

    Snip first = storage.storageCreate("start", "");
    assertEquals(List.of(first), storage.storageAll("second"));

    Snip next = storage.storageCreate("about", "");
    assertEquals(List.of(first, next), storage.storageAll("second"));
  }

  @SuppressWarnings("unchecked")
  private <T> T fake(Class<T> type) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
      case "getApplications" -> Map.of();
      case "storageAll" -> new ArrayList<>(stored);
      case "storageCreate" -> {
        Snip snip = snip((String) args[0]);
        stored.add(snip);
        yield snip;
      }
      default -> throw new UnsupportedOperationException(method.getName());
    });
  }

  private static Snip snip(String name) {
    return (Snip) Proxy.newProxyInstance(Snip.class.getClassLoader(), new Class<?>[]{Snip.class}, (proxy, method, args) -> switch (method.getName()) {
      case "getName", "toString" -> name;
      case "getApplication" -> "second";
      case "hashCode" -> name.hashCode();
      case "equals" -> proxy == args[0];
      default -> throw new UnsupportedOperationException(method.getName());
    });
  }
}
