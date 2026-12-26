package org.radeox.test.filter;

import junit.framework.TestCase;
import org.radeox.api.engine.IncludeRenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.BaseRenderEngine;
import org.radeox.engine.context.BaseRenderContext;

public class MacroFilterTest extends TestCase {
  private final Engine engine = new Engine();

  public void testIncludedPageIsEscaped() {
    assertEquals("a &#60;b onclick=x&#62; <b class=\"bold\">c</b> &#95;_d__", render("a {!page}"));
  }

  private String render(String text) {
    RenderContext context = new BaseRenderContext();
    context.setRenderEngine(engine);
    return engine.render(text, context);
  }

  private static class Engine extends BaseRenderEngine implements IncludeRenderEngine {
    public String include(String name) {
      return "<b onclick=x> __c__ \\__d__";
    }
  }
}
