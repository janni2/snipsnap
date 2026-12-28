package org.snipsnap.api.snip;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.app.Application;
import org.snipsnap.snip.SnipTestSupport;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SnipLinkTest extends SnipTestSupport {
  @Test
  public void testAddressesOfNames() {
    Application.get().getConfiguration().setEncodedSpace("+");
    assertEquals("start/2026-12-28/1", SnipLink.encode("start/2026-12-28/1"));
    assertEquals("SnipSnap:a+b", SnipLink.encode("SnipSnap:a b"));
    assertEquals("C%2B%2B+%26+%C3%84%3F%22%3C%25", SnipLink.encode("C++ & Ä?\"<%"));
    for (String space : List.of("+", "_", "")) {
      Application.get().getConfiguration().setEncodedSpace(space);
      for (String name : List.of("a b/c", "C++ & Ä?\"<%", "x:*~-.")) {
        assertEquals(name, SnipLink.decode(SnipLink.encode(name)), space);
      }
    }
  }
}
