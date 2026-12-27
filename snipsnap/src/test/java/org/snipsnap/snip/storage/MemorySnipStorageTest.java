package org.snipsnap.snip.storage;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.SnipStorage;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemorySnipStorageTest {
  private final List<Snip> stored = new ArrayList<>();

  @Test
  void firstSnipOfNewWikiIsListedOnce() {
    // the wiki is created while the server is running, the storage does not know it yet
    MemorySnipStorage storage = new MemorySnipStorage(fake(SnipStorage.class));

    Snip first = storage.storageCreate("start", "");
    assertEquals(List.of(first), storage.storageAll());

    Snip next = storage.storageCreate("about", "");
    assertEquals(List.of(next, first), storage.storageAll());
  }

  @SuppressWarnings("unchecked")
  private <T> T fake(Class<T> type) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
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
      case "hashCode" -> name.hashCode();
      case "equals" -> proxy == args[0];
      default -> throw new UnsupportedOperationException(method.getName());
    });
  }
}
