package org.snipsnap.user;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class BasicLoginTest {
  @Test
  public void testLogin() {
    assertEquals(new BasicLogin("arte", "a:b"), BasicLogin.of("Basic " + encode("arte:a:b")));
    assertEquals(new BasicLogin("jürgen", "geheim"), BasicLogin.of("basic " + encode("jürgen:geheim")));
    assertEquals(new BasicLogin("arte", ""), BasicLogin.of("Basic " + encode("arte:")));
  }

  @Test
  public void testInvalidHeaders() {
    assertNull(BasicLogin.of(null));
    assertNull(BasicLogin.of(""));
    assertNull(BasicLogin.of("Bearer token"));
    assertNull(BasicLogin.of("Basic"));
    assertNull(BasicLogin.of("Basic ???"));
    assertNull(BasicLogin.of("Basic " + encode("arte")));
  }

  private static String encode(String text) {
    return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
  }
}
