package org.radeox.engine;

import java.io.IOException;
import java.io.Writer;
import java.util.Map;

import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.macro.BaseMacro;
import org.radeox.macro.MacroRepository;
import org.radeox.macro.parameter.MacroParameter;

/** A wiki that knows only the page Recipes and the macro {@code {greet}}. */
class ExampleEngine extends MarkdownRenderEngine {
  ExampleEngine() {
    MacroRepository.getInstance().add(new GreetMacro());
  }

  String render(String text) {
    RenderContext context = new BaseRenderContext();
    context.setParameters(Map.of("name", "Anna"));
    return render(text, context);
  }

  @Override
  public String getName() {
    return "example";
  }

  @Override
  protected String link(String page, String text, String heading) {
    return !page.equals("Recipes") ? "[create " + page + "]"
        : "<a href=\"/space/" + page + (heading == null ? "" : "#" + heading) + "\">" + text + "</a>";
  }

  @Override
  protected String include(String page) {
    return page.equals("Recipes") ? "Take **eggs**, {!Recipes}" : null;
  }

  @Override
  protected String imageUrl(String address, RenderContext context) {
    return address.startsWith("http") ? null : "/space/Example/" + address;
  }

  private static class GreetMacro extends BaseMacro {
    public String getName() {
      return "greet";
    }

    public void execute(Writer writer, MacroParameter params) throws IOException {
      if (params.getLength() == 0) {
        throw new IllegalArgumentException("a name is missing");
      }
      writer.write("Hello " + params.get("name", 0));
    }
  }
}
