package org.snipsnap.render;

import java.io.IOException;
import java.io.Writer;
import java.util.Map;

import org.snipsnap.api.render.context.SnipRenderContext;
import org.snipsnap.render.macro.Macro;
import org.snipsnap.render.macro.MacroRepository;
import org.snipsnap.render.macro.MacroParameter;

/** A wiki that knows only the page Recipes and the macro {@code {greet}}. */
class ExampleEngine extends MarkdownRenderEngine {
  ExampleEngine() {
    MacroRepository.getInstance().add(new GreetMacro());
  }

  String render(String text) {
    return render(text, new SnipRenderContext(null, Map.of("name", "Anna")));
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
  protected String imageUrl(String address, SnipRenderContext context) {
    return address.startsWith("http") ? null : "/space/Example/" + address;
  }

  private static class GreetMacro extends Macro {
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
