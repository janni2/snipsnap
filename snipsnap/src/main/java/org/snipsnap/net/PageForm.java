package org.snipsnap.net;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Fields;
import org.snipsnap.snip.PageType;
import org.snipsnap.snip.PageType.Kind;

/**
 * The form to edit a page, with an input for each field above the text.
 *
 * @param type name of the type, empty without one
 * @param types names of the types to choose from
 */
public record PageForm(String type, List<String> types, List<Input> inputs, String text) {
  private static final Pattern PAGE = Pattern.compile("\\[\\[([^\\[\\]|#,]+)]]");

  /** @param hint what is wrong with the value, the end of the key of a message, or null */
  public record Input(String name, String kind, boolean required, List<String> options, String value, String hint) {
  }

  static PageForm of(String content, SnipSpace space) {
    Fields fields = Fields.of(content);
    String name = fields.get(PageType.FIELD).orElse("");
    Optional<PageType> type = PageType.load(space, name);
    List<Fields.Field> values = new ArrayList<>(fields.all());
    values.removeIf(value -> value.name().equalsIgnoreCase(PageType.FIELD));

    List<Input> inputs = new ArrayList<>();
    for (PageType.Field field : type.map(PageType::fields).orElse(List.of())) {
      Optional<Fields.Field> value = values.stream().filter(one -> one.name().equalsIgnoreCase(field.name())).findFirst();
      value.ifPresent(values::remove);
      inputs.add(input(field, value.map(Fields.Field::value).orElse("")));
    }
    // fields that the type does not know are kept
    values.forEach(value -> inputs.add(new Input(value.name(), "text", false, List.of(), value.value(), null)));

    List<String> types = new ArrayList<>(PageType.names(space));
    if (!name.isEmpty() && !types.contains(name)) {
      types.add(name);
    }
    return new PageForm(name, types, inputs, content.substring(fields.end()));
  }

  private static Input input(PageType.Field field, String value) {
    String hint = field.check(value).orElse(null);
    boolean wrong = hint != null && !value.isEmpty();
    // the browser would not show a wrong value in an input for a number or a date
    String kind = switch (field.kind()) {
      case NUMBER -> wrong ? "text" : "number";
      case DATE -> wrong ? "text" : "date";
      case CHOICE, YES_NO -> "choice";
      case PAGES -> isListOfPages(value) ? "pages" : "text";
      case TEXT -> "text";
    };
    List<String> options = new ArrayList<>(kind.equals("choice") ? field.details() : List.of());
    if (kind.equals("choice") && wrong) {
      options.add(value);
    }
    return new Input(field.name(), kind, field.required(), options, kind.equals("pages") ? PAGE.matcher(value).replaceAll("$1") : value, hint);
  }

  /** Then the brackets can be left out in the form. */
  private static boolean isListOfPages(String value) {
    return value.isBlank() || Arrays.stream(value.split(",")).allMatch(page -> PAGE.matcher(page.strip()).matches());
  }

  /** The text of the page with the fields at the top, or null if the request has neither a text nor a type. */
  static String read(HttpServletRequest request) {
    String text = request.getParameter("content");
    String type = request.getParameter("type");
    if (text == null && type == null) {
      return null;
    }
    List<Fields.Field> fields = new ArrayList<>();
    if (type != null) {
      fields.add(new Fields.Field(PageType.FIELD, type));
    }
    String[] names = values(request, "field.name");
    String[] kinds = values(request, "field.kind");
    String[] values = values(request, "field.value");
    for (int i = 0; i < Math.min(names.length, Math.min(kinds.length, values.length)); i++) {
      fields.add(new Fields.Field(names[i], kinds[i].equals("pages") ? linkPages(values[i]) : values[i]));
    }
    return Fields.write(fields, text == null ? "" : text);
  }

  private static String[] values(HttpServletRequest request, String name) {
    String[] values = request.getParameterValues(name);
    return values == null ? new String[0] : values;
  }

  private static String linkPages(String value) {
    return Arrays.stream(value.split(",")).map(String::strip).filter(page -> !page.isEmpty())
        .map(page -> page.contains("[") ? page : "[[" + page + "]]").collect(Collectors.joining(", "));
  }
}
