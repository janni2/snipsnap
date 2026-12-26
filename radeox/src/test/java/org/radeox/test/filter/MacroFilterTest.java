package org.radeox.test.filter;

import org.junit.jupiter.api.Test;
import org.radeox.api.engine.IncludeRenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.BaseRenderEngine;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.macro.BaseMacro;
import org.radeox.macro.LateMacro;
import org.radeox.macro.MacroRepository;
import org.radeox.macro.parameter.MacroParameter;

import java.io.IOException;
import java.io.Writer;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MacroFilterTest {
  private final Engine engine = new Engine();

  @Test
  public void testIncludedPageIsEscaped() {
    assertEquals("a &#60;b onclick=x&#62; <b class=\"bold\">c</b> &#95;_d__", render("a {!page}"));
  }

  @Test
  public void testNothingTouchesTheResultOfALateMacro() {
    engine.render("", new BaseRenderContext());
    MacroRepository.getInstance().put("late", new Late());

    assertEquals("<b class=\"bold\">a</b> __b__ Ctrl-C {hello:x} {!page}", render("__a__ {late}"));
    assertEquals("<blockquote class=\"quote\">__b__ Ctrl-C {hello:x} {!page}</blockquote>", render("{quote}{late}{quote}"));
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

  private static class Late extends BaseMacro implements LateMacro {
    public String getName() {
      return "late";
    }

    public void execute(Writer writer, MacroParameter params) throws IOException {
      writer.write("__b__ Ctrl-C {hello:x} {!page}");
    }
  }
}
