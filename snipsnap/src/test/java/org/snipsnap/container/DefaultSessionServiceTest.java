package org.snipsnap.container;

import org.junit.jupiter.api.Test;

import javax.security.auth.x500.X500Principal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class DefaultSessionServiceTest {
  @Test
  public void testUserOfACertificate() {
    X500Principal owner = new X500Principal("EMAILADDRESS=anna@example.com, UID=\"anna, the first\", CN=Anna, O=Kite");
    assertEquals("anna, the first", DefaultSessionService.getPart(owner, "UID"));
    assertEquals("anna@example.com", DefaultSessionService.getPart(owner, "emailAddress"));
    assertNull(DefaultSessionService.getPart(owner, "OU"));
  }
}
