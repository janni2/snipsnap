package org.snipsnap.render;

import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableBody;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.Image;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Node;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.DefaultUrlSanitizer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.html.HtmlWriter;
import org.snipsnap.api.render.context.SnipRenderContext;
import org.snipsnap.render.Markdown.FieldRow;
import org.snipsnap.render.Markdown.FieldTable;
import org.snipsnap.render.Markdown.MacroBlock;
import org.snipsnap.render.Markdown.MacroCall;
import org.snipsnap.render.Markdown.PageLink;
import org.snipsnap.render.macro.Macro;
import org.snipsnap.render.macro.MacroRepository;
import org.snipsnap.render.code.SourceCodeFormatter;
import org.snipsnap.render.macro.MacroParameter;
import org.snipsnap.util.Encoder;
import org.snipsnap.container.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Turns Markdown into HTML. What it cannot know about the wiki, the subclass answers. */
public abstract class MarkdownRenderEngine implements RenderEngine {
  private static final Logger LOG = LoggerFactory.getLogger(MarkdownRenderEngine.class);

  private final Map<String, SourceCodeFormatter> formatters = new HashMap<>();

  protected MarkdownRenderEngine() {
    for (SourceCodeFormatter formatter : Service.providers(SourceCodeFormatter.class)) {
      formatters.put(formatter.getName(), formatter);
    }
  }

  /** The HTML of a link to a page, whether it exists or not. The heading can be null. */
  protected abstract String link(String page, String text, String heading);

  /** The text of a page that is included in another one, or null. */
  protected abstract String include(String page);

  /** The address of an image, or null if it must not be shown. */
  protected abstract String imageUrl(String address, SnipRenderContext context);

  @Override
  public String render(String content, SnipRenderContext context) {
    return render(content, context, false);
  }

  private String render(String content, SnipRenderContext context, boolean included) {
    // a renderer is cheap, and its nodes need the context
    return HtmlRenderer.builder().extensions(Markdown.EXTENSIONS).escapeHtml(true).sanitizeUrls(true)
        .urlSanitizer(new DefaultUrlSanitizer(List.of("http", "https", "mailto")))
        .attributeProviderFactory(attributes -> MarkdownRenderEngine::addClass)
        .nodeRendererFactory(html -> new WikiRenderer(html, context, included))
        .build().render(Markdown.parse(content));
  }

  /** The names that the themes use. */
  private static void addClass(Node node, String tag, Map<String, String> attributes) {
    if (node instanceof Heading heading) {
      attributes.put("class", "heading-1" + "-1".repeat(heading.getLevel() - 1));
    } else if (node instanceof TableBlock) {
      attributes.put("class", "wiki-table");
    } else if (node instanceof TableRow && node.getParent() instanceof TableBody) {
      boolean odd = true;
      for (Node row = node.getPrevious(); row != null; row = row.getPrevious()) {
        odd = !odd;
      }
      attributes.put("class", odd ? "table-odd" : "table-even");
    } else if (node instanceof BlockQuote) {
      attributes.put("class", "quote");
    }
  }

  private final class WikiRenderer implements NodeRenderer {
    private final HtmlNodeRendererContext renderer;
    private final HtmlWriter html;
    private final SnipRenderContext context;
    private final boolean included;

    private WikiRenderer(HtmlNodeRendererContext renderer, SnipRenderContext context, boolean included) {
      this.renderer = renderer;
      this.html = renderer.getWriter();
      this.context = context;
      this.included = included;
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
      return Set.of(FieldTable.class, FieldRow.class, PageLink.class, MacroCall.class, MacroBlock.class, Image.class, FencedCodeBlock.class, IndentedCodeBlock.class);
    }

    @Override
    public void render(Node node) {
      switch (node) {
        case FieldTable table -> renderFields(table);
        case FieldRow row -> renderField(row);
        case PageLink link -> html.raw(link(link.getPage(), link.getText(),
            link.getHeading() == null ? null : Markdown.headingId(link.getHeading())));
        case MacroCall call -> renderCall(call);
        case MacroBlock block -> renderBlock(block);
        case Image image -> renderImage(image);
        case FencedCodeBlock code -> renderCode(code.getInfo().trim().split("\\s", 2)[0], code.getLiteral());
        case IndentedCodeBlock code -> renderCode("", code.getLiteral());
        default -> throw new IllegalArgumentException(node.toString());
      }
    }

    private void renderFields(FieldTable table) {
      html.line();
      html.raw("<table class=\"wiki-table fields\">");
      html.line();
      renderChildren(table);
      html.raw("</table>");
      html.line();
    }

    private void renderField(FieldRow row) {
      html.raw("<tr><th>");
      html.text(row.name);
      html.raw("</th><td>");
      renderChildren(row);
      html.raw("</td></tr>");
      html.line();
    }

    private void renderBlock(MacroBlock block) {
      html.line();
      renderChildren(block);
      html.line();
    }

    private void renderChildren(Node parent) {
      for (Node child = parent.getFirstChild(); child != null; child = child.getNext()) {
        renderer.render(child);
      }
    }

    private void renderCall(MacroCall call) {
      Macro macro = MacroRepository.getInstance().get(call.name);
      if (call.name.startsWith("$")) {
        Object value = context.getParameters().get(call.name.substring(1));
        html.raw(null == value ? "" : value.toString());
      } else if (call.name.startsWith("!") && !included) {
        String page = call.name.substring(1).trim();
        String text = include(page);
        html.raw(null == text ? Encoder.escape(page) + " not found." : MarkdownRenderEngine.this.render(text, context, true));
      } else if (null != macro) {
        execute(macro, call);
      } else {
        html.text("{" + call.source + "}");
      }
    }

    private void execute(Macro macro, MacroCall call) {
      try {
        // macros can write their parameters without thinking of tags
        String parameters = null == call.parameters ? null : call.parameters.replace("<", "&#60;").replace(">", "&#62;");
        StringWriter writer = new StringWriter();
        macro.execute(writer, new MacroParameter(context, parameters));
        html.raw(writer.toString());
      } catch (IllegalArgumentException e) {
        renderError(call, e);
      } catch (Throwable e) {
        LOG.warn("unable to execute macro {}", call.name, e);
        renderError(call, e);
      }
    }

    private void renderError(MacroCall call, Throwable e) {
      html.raw("<span class=\"error\">" + call.name + ": " + Encoder.escapeAttribute(e.getMessage()) + "</span>");
    }

    private void renderImage(Image image) {
      String text = Markdown.textOf(image);
      String url = imageUrl(renderer.urlSanitizer().sanitizeImageUrl(image.getDestination()), context);
      if (null == url) {
        html.text(text);
        return;
      }
      html.raw("<img src=\"" + Encoder.escapeAttribute(url.replace(" ", "%20")) + "\" alt=\"" + Encoder.escapeAttribute(text) + "\""
          + (null == image.getTitle() ? "" : " title=\"" + Encoder.escapeAttribute(image.getTitle()) + "\"") + "/>");
    }

    private void renderCode(String language, String code) {
      html.line();
      if (language.equals("mermaid")) {
        // drawn by a script of the page
        html.raw("<pre class=\"mermaid\">");
        html.text(code.strip());
        html.raw("</pre>");
      } else {
        SourceCodeFormatter formatter = formatters.get(language);
        html.raw("<div class=\"code\"><pre>");
        if (null == formatter) {
          html.text(code);
        } else {
          html.raw(formatter.format(code));
        }
        html.raw("</pre></div>");
      }
      html.line();
    }
  }
}
