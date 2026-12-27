package org.snipsnap.net.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class InitFilterTest {
  @Test
  public void testOnlyOwnImages() {
    assertEquals("img-src 'self' data: https://wiki.example.org:8443/", InitFilter.ownImagesOnly("https://wiki.example.org:8443/wiki"));
    assertEquals("img-src 'self' data: http://localhost:8668/", InitFilter.ownImagesOnly("http://localhost:8668"));
  }
}
