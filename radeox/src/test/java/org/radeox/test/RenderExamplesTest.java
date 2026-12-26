package org.radeox.test;

import org.junit.jupiter.api.Test;
import org.radeox.api.engine.ImageRenderEngine;
import org.radeox.api.engine.IncludeRenderEngine;
import org.radeox.api.engine.WikiRenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.BaseRenderEngine;
import org.radeox.engine.context.BaseRenderContext;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Renders examples.txt and compares the result with examples.html. The HTML was written
 * by the jar of 2004 that SnipSnap used before the sources were added, so this test shows
 * every change of the output. Examples are separated by a line with ====.
 */
public class RenderExamplesTest {
  private static final String SEPARATOR = "\n====\n";

  @Test
  public void testExamples() throws IOException {
    String[] examples = read("examples.txt").split(SEPARATOR);
    String[] expected = read("examples.html").split(SEPARATOR, -1);
    assertEquals(examples.length, expected.length);

    WikiEngine engine = new WikiEngine();
    for (int i = 0; i < examples.length; i++) {
      RenderContext context = new BaseRenderContext();
      context.setRenderEngine(engine);
      assertEquals(expected[i], engine.render(examples[i], context), examples[i]);
    }
  }

  private String read(String name) throws IOException {
    try (InputStream in = getClass().getResourceAsStream(name)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }

  /** Knows all pages except those whose name starts with "Missing". */
  private static class WikiEngine extends BaseRenderEngine
    implements WikiRenderEngine, IncludeRenderEngine, ImageRenderEngine {

    public boolean exists(String name) {
      return !name.startsWith("Missing");
    }

    public boolean showCreate() {
      return true;
    }

    public void appendLink(StringBuffer buffer, String name, String view, String anchor) {
      buffer.append("<LINK " + name + "|" + view + "#" + anchor + ">");
    }

    public void appendLink(StringBuffer buffer, String name, String view) {
      buffer.append("<LINK " + name + "|" + view + ">");
    }

    public void appendCreateLink(StringBuffer buffer, String name, String view) {
      buffer.append("<CREATE " + name + "|" + view + ">");
    }

    public String include(String name) {
      return "included " + name;
    }

    public String getExternalImageLink() {
      return "<EXT>";
    }
  }
}
