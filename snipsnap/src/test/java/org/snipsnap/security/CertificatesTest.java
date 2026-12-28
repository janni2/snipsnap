package org.snipsnap.security;

import org.junit.jupiter.api.Test;

import javax.security.auth.x500.X500Principal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class CertificatesTest {
  @Test
  public void testUserOfACertificate() {
    X500Principal owner = new X500Principal("EMAILADDRESS=anna@example.com, UID=\"anna, the first\", CN=Anna, O=Kite");
    assertEquals("anna, the first", Certificates.getPart(owner, "UID"));
    assertEquals("anna@example.com", Certificates.getPart(owner, "emailAddress"));
    assertNull(Certificates.getPart(owner, "OU"));
  }
}
