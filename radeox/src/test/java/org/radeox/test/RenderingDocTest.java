package org.radeox.test;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.radeox.api.engine.RenderEngine;
import org.radeox.api.engine.WikiRenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.filter.Filter;
import org.radeox.filter.FilterPipe;
import org.radeox.filter.context.BaseFilterContext;
import org.radeox.filter.context.FilterContext;
import org.radeox.util.Encoder;
import org.radeox.util.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Keeps docs/rendering.adoc true: "=== BoldFilter" is followed by blocks with a text and what this
 * filter makes of it, "=== All filters" by blocks with a text and the finished HTML. The filters
 * have to be described in the order in which they run.
 */
public class RenderingDocTest {
  private static final Path DOCUMENT = Path.of("../docs/rendering.adoc");
  private static final Pattern BLOCK = Pattern.compile("^----\n(.*?)\n----$", Pattern.MULTILINE | Pattern.DOTALL);

  private final FilterPipe pipe = new FilterPipe();
  private final List<Filter> filters = new ArrayList<>();

  @BeforeEach
  protected void setUp() {
    Service.providers(Filter.class).forEach(pipe::addFilter);
    pipe.init();
    for (int i = 0; i < Service.providers(Filter.class).size(); i++) {
      filters.add(pipe.getFilter(i));
    }
  }

  @Test
  public void testExamples() throws IOException {
    List<String> described = new ArrayList<>();
    for (String section : Files.readString(DOCUMENT).replace("\r\n", "\n").split("(?m)^=+ ")) {
      String title = section.lines().findFirst().orElse("");
      List<String> blocks = BLOCK.matcher(section).results().map(block -> block.group(1)).toList();
      if (title.endsWith("Filter") && !blocks.isEmpty()) {
        described.add(title);
        Filter filter = filters.stream().filter(f -> f.getClass().getSimpleName().equals(title)).findFirst().orElseThrow();
        for (int i = 0; i < blocks.size(); i += 2) {
          assertEquals(blocks.get(i + 1), filter.filter(blocks.get(i), context()), title);
        }
      } else if (title.equals("All filters")) {
        for (int i = 0; i < blocks.size(); i += 2) {
          assertEquals(blocks.get(i + 1), pipe.filter(blocks.get(i), context()), title);
        }
      }
    }
    assertEquals(filters.stream().map(f -> f.getClass().getSimpleName()).distinct().toList(), described);
  }

  private static FilterContext context() {
    RenderContext renderContext = new BaseRenderContext();
    renderContext.setRenderEngine(new WikiEngine());
    renderContext.setParameters(Map.of("name", "Anna"));
    FilterContext context = new BaseFilterContext();
    context.setRenderContext(renderContext);
    return context;
  }

  /** Knows the page Recipes only. */
  private static class WikiEngine implements RenderEngine, WikiRenderEngine {
    public String getName() {
      return "example";
    }

    public String render(String content, RenderContext context) {
      return content;
    }

    public boolean exists(String name) {
      return name.equals("Recipes");
    }

    public boolean showCreate() {
      return true;
    }

    public void appendLink(StringBuffer buffer, String name, String view, String anchor) {
      appendLink(buffer, name + "#" + anchor, view);
    }

    public void appendLink(StringBuffer buffer, String name, String view) {
      buffer.append("<a href=\"/space/" + name + "\">" + view + "</a>");
    }

    public void appendCreateLink(StringBuffer buffer, String name, String view) {
      buffer.append("&#91;create <a href=\"/exec/new?name=" + name + "\">" + Encoder.escape(name) + "</a>&#93;");
    }
  }
}
