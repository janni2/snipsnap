package org.snipsnap.snip;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableBody;
import org.commonmark.node.Node;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Fields;
import org.snipsnap.render.Markdown;

/**
 * What pages of the same type have in common, described by a page like {@code Type/Meeting}: the first table has the
 * name, the kind and the details of each field, the text below is the template for new pages.
 */
public record PageType(String name, List<Field> fields, String template) {
  /** The field that says which type a page has. */
  public static final String FIELD = "Type";
  private static final String PREFIX = "Type/";
  private static final String REQUIRED = "required";

  public enum Kind {
    TEXT, NUMBER, DATE, CHOICE, YES_NO, PAGES;

    private static Kind of(String name) {
      String constant = name.strip().toUpperCase(Locale.ROOT).replace('/', '_');
      return Arrays.stream(values()).filter(kind -> kind.name().equals(constant)).findFirst().orElse(TEXT);
    }
  }

  /** @param details the values of a choice, or the type of the pages */
  public record Field(String name, Kind kind, boolean required, List<String> details) {
    /** What is wrong with the value, the end of the key of a message. */
    public Optional<String> check(String value) {
      if (value.isBlank()) {
        return required ? Optional.of("required") : Optional.empty();
      }
      boolean fits = switch (kind) {
        case NUMBER -> value.matches("-?\\d+(\\.\\d+)?");
        case DATE -> isDate(value);
        case CHOICE, YES_NO -> details.contains(value);
        case TEXT, PAGES -> true;
      };
      return fits ? Optional.empty() : Optional.of(kind == Kind.YES_NO ? "choice" : kind.name().toLowerCase(Locale.ROOT));
    }

    private static boolean isDate(String value) {
      try {
        LocalDate.parse(value);
        return true;
      } catch (DateTimeParseException e) {
        return false;
      }
    }
  }

  /** The names of all types. */
  public static List<String> names(SnipSpace space) {
    return space.getAll().stream().map(Snip::getName).filter(name -> name.startsWith(PREFIX) && name.length() > PREFIX.length())
        .map(name -> name.substring(PREFIX.length())).sorted(String.CASE_INSENSITIVE_ORDER).toList();
  }

  public static Optional<PageType> load(SnipSpace space, String name) {
    String page = PREFIX + name;
    return name.isBlank() || !space.exists(page) ? Optional.empty() : Optional.of(of(name, space.load(page).getContent()));
  }

  static PageType of(String name, String content) {
    for (Node node = Markdown.parse(content).getFirstChild(); node != null; node = node.getNext()) {
      if (node instanceof TableBlock) {
        var last = node.getSourceSpans().getLast();
        String below = content.substring(last.getInputIndex() + last.getLength());
        return new PageType(name, readFields(node), below.replaceFirst("^(\\h*\\R)+", ""));
      }
    }
    return new PageType(name, List.of(), content.substring(Fields.of(content).end()));
  }

  private static List<Field> readFields(Node table) {
    List<Field> fields = new ArrayList<>();
    for (Node part = table.getFirstChild(); part != null; part = part.getNext()) {
      for (Node row = part instanceof TableBody ? part.getFirstChild() : null; row != null; row = row.getNext()) {
        List<String> cells = new ArrayList<>();
        for (Node cell = row.getFirstChild(); cell != null; cell = cell.getNext()) {
          cells.add(Markdown.textOf(cell).strip());
        }
        // the parser adds the cells that are missing in a row
        if (!cells.getFirst().isEmpty() && !cells.getFirst().contains(":") && !cells.getFirst().equalsIgnoreCase(FIELD)) {
          fields.add(field(cells.getFirst(), cells.size() < 2 ? "" : cells.get(1), cells.size() < 3 ? "" : cells.get(2)));
        }
      }
    }
    return List.copyOf(fields);
  }

  private static Field field(String name, String kindName, String detailText) {
    Kind kind = Kind.of(kindName);
    List<String> details = Arrays.stream(detailText.split(",")).map(String::strip).filter(detail -> !detail.isEmpty()).toList();
    boolean required = details.stream().anyMatch(REQUIRED::equalsIgnoreCase);
    details = kind == Kind.YES_NO ? List.of("yes", "no") : details.stream().filter(detail -> !detail.equalsIgnoreCase(REQUIRED)).toList();
    return new Field(name, kind, required, details);
  }
}
