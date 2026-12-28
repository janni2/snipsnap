package org.snipsnap.snip;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.SnipSpace;

import java.io.StringWriter;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SnipPathTest extends SnipTestSupport {
  @Test
  public void testNamesAreText() {
    SnipSpace space = (SnipSpace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{SnipSpace.class},
      (proxy, method, arguments) -> method.getName().equals("exists"));
    StringWriter writer = new StringWriter();
    new SnipPath(new SnipImpl("<b>one</b>/<i>two</i>", "text")).append(writer, space);
    String html = writer.toString();
    assertTrue(html.contains("one") && html.contains("two"), html);
    assertFalse(html.contains("<b>") || html.contains("<i>"), html);
  }
}
