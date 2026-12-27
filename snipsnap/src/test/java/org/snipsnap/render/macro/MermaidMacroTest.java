package org.snipsnap.render.macro;

import org.junit.jupiter.api.Test;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.BaseRenderEngine;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.macro.MacroRepository;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MermaidMacroTest {
  private final BaseRenderEngine engine = new BaseRenderEngine();

  @Test
  public void testTheDescriptionStaysAsItIs() {
    String diagram = """
      flowchart TD
        A[Start] --> B{link}
        B -->|yes| C(["__Ctrl-C__ ..."])

        - a list
        1 heading
        %% http://example.org {quote}x{quote} \u20ac \ud83d\ude00
        class D { <<interface>> }""";
    String html = render("{mermaid}\n" + diagram + "\n{mermaid}");
    assertTrue(html.startsWith("<pre class=\"mermaid\">") && html.endsWith("</pre>"), html);
    String content = html.substring(21, html.length() - 6);
    assertFalse(content.contains("<"), content);
    assertEquals(diagram, decode(content));
  }

  @Test
  public void testMissingDiagram() {
    assertTrue(render("{mermaid}").contains("class=\"error\""));
  }

  private static String decode(String html) {
    return Pattern.compile("&#(\\d+);").matcher(html)
      .replaceAll(match -> Matcher.quoteReplacement(Character.toString(Integer.parseInt(match.group(1)))));
  }

  private String render(String text) {
    engine.render("", new BaseRenderContext());
    MacroRepository.getInstance().put("mermaid", new MermaidMacro());
    RenderContext context = new BaseRenderContext();
    context.setRenderEngine(engine);
    return engine.render(text, context);
  }
}
