package org.snipsnap.render;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.heading.anchor.HeadingAnchorExtension;
import org.commonmark.ext.heading.anchor.IdGenerator;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Block;
import org.commonmark.node.Code;
import org.commonmark.node.CustomBlock;
import org.commonmark.node.CustomNode;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.SourceSpan;
import org.commonmark.node.Text;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.InlineParserContext;
import org.commonmark.parser.Parser;
import org.commonmark.parser.beta.InlineContentParser;
import org.commonmark.parser.beta.InlineContentParserFactory;
import org.commonmark.parser.beta.InlineParserState;
import org.commonmark.parser.beta.LinkInfo;
import org.commonmark.parser.beta.LinkResult;
import org.commonmark.parser.beta.ParsedInline;
import org.commonmark.parser.beta.Position;
import org.commonmark.parser.beta.Scanner;
import org.commonmark.text.AsciiMatcher;
import org.commonmark.text.CharMatcher;

/** The markup of SnipSnap: Markdown with tables, and with links to pages like {@code [[page]]} and macros like {@code {name}}. */
public final class Markdown {
  static final List<Extension> EXTENSIONS = List.of(TablesExtension.create(), StrikethroughExtension.create(),
      AutolinkExtension.create(), HeadingAnchorExtension.create());

  private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
      .linkProcessor(Markdown::readPageLink).customInlineContentParserFactory(new MacroParser())
      .postProcessor(Markdown::unwrapMacros).build();

  private Markdown() {
  }

  /** The first node is a {@link FieldTable} if the text begins with fields. */
  public static Node parse(String text) {
    Fields fields = Fields.of(text);
    if (fields.all().isEmpty()) {
      return PARSER.parse(text);
    }
    // with spaces instead of the fields, the nodes still know where they are in the text
    Node document = PARSER.parse(" ".repeat(fields.end() - 1) + "\n" + text.substring(fields.end()));
    Node table = new FieldTable();
    fields.all().forEach(field -> table.appendChild(FieldRow.of(field)));
    document.prependChild(table);
    return document;
  }

  /** The address of a heading on its page. */
  public static String headingId(String heading) {
    return IdGenerator.builder().build().generateId(heading);
  }

  /** The pages a text links to, also in its fields. */
  public static Set<String> linkedPages(String text) {
    Set<String> pages = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    parse(text).accept(new AbstractVisitor() {
      @Override
      public void visit(CustomNode custom) {
        if (custom instanceof PageLink link) {
          pages.add(link.getPage());
        }
        super.visit(custom);
      }
    });
    return pages;
  }

  /** The text below a node without any markup. */
  public static String textOf(Node node) {
    StringBuilder result = new StringBuilder();
    node.accept(new AbstractVisitor() {
      @Override
      public void visit(Text text) {
        result.append(text.getLiteral());
      }

      @Override
      public void visit(Code code) {
        result.append(code.getLiteral());
      }

      @Override
      public void visit(SoftLineBreak lineBreak) {
        result.append(' ');
      }

      @Override
      public void visit(CustomNode custom) {
        if (custom instanceof PageLink link) {
          result.append(link.getText());
        }
        super.visit(custom);
      }
    });
    return result.toString();
  }

  /** {@code [[page]]}, {@code [[page|text]]} or {@code [[page#heading]]}. */
  public static final class PageLink extends CustomNode {
    private final String page;
    private final String heading;
    private final String text;

    private PageLink(String page, String heading, String text) {
      this.page = page;
      this.heading = heading;
      this.text = text;
    }

    private static PageLink of(String source) {
      int bar = source.indexOf('|');
      String page = (bar == -1 ? source : source.substring(0, bar)).trim();
      String text = bar == -1 ? "" : source.substring(bar + 1).trim();
      int hash = page.lastIndexOf('#');
      String heading = null;
      if (hash > 0 && hash < page.length() - 1) {
        heading = page.substring(hash + 1).trim();
        page = page.substring(0, hash).trim();
      }
      return page.isEmpty() ? null : new PageLink(page, heading, text.isEmpty() ? page : text);
    }

    public String getPage() {
      return page;
    }

    /** The heading to go to, or null. */
    public String getHeading() {
      return heading;
    }

    public String getText() {
      return text;
    }
  }

  /** The fields at the top of a page, each is a {@link FieldRow}. */
  static final class FieldTable extends CustomBlock {
  }

  /** The nodes below are those of the value, which can have links. */
  static final class FieldRow extends CustomBlock {
    final String name;

    private FieldRow(String name) {
      this.name = name;
    }

    private static FieldRow of(Fields.Field field) {
      FieldRow row = new FieldRow(field.name());
      Node value = PARSER.parse(field.value()).getFirstChild();
      boolean line = value != null && value.getNext() == null && (value instanceof Paragraph || value instanceof MacroBlock);
      if (!line) { // a number with a dot would be a list
        row.appendChild(new Text(field.value()));
      }
      while (line && value.getFirstChild() != null) {
        row.appendChild(value.getFirstChild());
      }
      return row;
    }
  }

  /** {@code {name:parameters}}, or {@code {!page}} to include a page, or {@code {$name}} for a parameter of the request. */
  static final class MacroCall extends CustomNode {
    private static final Pattern SOURCE = Pattern.compile("(!.+|\\$[\\w-]+|[\\w-]+)", Pattern.DOTALL);
    private static final Pattern WITH_PARAMETERS = Pattern.compile("([\\w-]+):(.*)", Pattern.DOTALL);

    final String source;
    final String name;
    final String parameters;

    private MacroCall(String source, String name, String parameters) {
      this.source = source;
      this.name = name;
      this.parameters = parameters;
    }

    private static MacroCall of(String source) {
      Matcher matcher = WITH_PARAMETERS.matcher(source);
      if (matcher.matches()) {
        return new MacroCall(source, matcher.group(1), matcher.group(2));
      }
      return SOURCE.matcher(source).matches() ? new MacroCall(source, source, null) : null;
    }
  }

  /** Stands for a paragraph with nothing but macros. They write blocks like tables and lists, which a paragraph cannot hold. */
  static final class MacroBlock extends CustomBlock {
  }

  private static Node unwrapMacros(Node document) {
    document.accept(new AbstractVisitor() {
      @Override
      public void visit(Paragraph paragraph) {
        for (Node child = paragraph.getFirstChild(); child != null; child = child.getNext()) {
          if (!(child instanceof MacroCall || child instanceof SoftLineBreak || child instanceof HardLineBreak)) {
            return;
          }
        }
        Block block = new MacroBlock();
        block.setSourceSpans(paragraph.getSourceSpans());
        paragraph.insertBefore(block);
        while (paragraph.getFirstChild() != null) {
          block.appendChild(paragraph.getFirstChild());
        }
        paragraph.unlink();
      }
    });
    return document;
  }

  /** Called for the inner brackets of {@code [[page]]}. */
  private static LinkResult readPageLink(LinkInfo link, Scanner scanner, InlineParserContext context) {
    // an escaped bracket is a text of two signs
    boolean opened = link.openingBracket().getPrevious() instanceof Text text && text.getLiteral().equals("[")
        && text.getSourceSpans().stream().mapToInt(SourceSpan::getLength).sum() == 1;
    if (!opened || link.destination() != null || link.label() != null || !scanner.next(']')) {
      return LinkResult.none();
    }
    PageLink result = PageLink.of(link.text(scanner));
    if (result == null) {
      return LinkResult.none();
    }
    // the parser still knows the outer bracket, so it cannot be removed
    ((Text) link.openingBracket().getPrevious()).setLiteral("");
    return LinkResult.replaceWith(result, scanner.position());
  }

  private static final class MacroParser implements InlineContentParserFactory, InlineContentParser {
    private static final CharMatcher BRACE = AsciiMatcher.builder().c('{').c('}').build();

    @Override
    public Set<Character> getTriggerCharacters() {
      return Set.of('{');
    }

    @Override
    public InlineContentParser create() {
      return this;
    }

    @Override
    public ParsedInline tryParse(InlineParserState state) {
      Scanner scanner = state.scanner();
      scanner.next();
      Position start = scanner.position();
      // stops at the next opening brace, so that a text full of them is not read again for each one
      if (scanner.find(BRACE) < 1 || scanner.peek() != '}') {
        return ParsedInline.none();
      }
      MacroCall call = MacroCall.of(scanner.getSource(start, scanner.position()).getContent());
      scanner.next();
      return call == null ? ParsedInline.none() : ParsedInline.of(call, scanner.position());
    }
  }
}
