package org.snipsnap.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The facts at the top of a page, one in each line between two lines of {@code ---}. Other tools call it front matter. If
 * there is a line that is no field, all of it is normal text.
 *
 * @param end where the text below the fields begins, 0 without fields
 */
public record Fields(List<Field> all, int end) {
  private static final Pattern FIELD = Pattern.compile("([^\\s:][^:]*):(?:\\s+(.*))?");
  private static final Pattern NAME = Pattern.compile("[^\\s:][^:\\r\\n]*");
  private static final Pattern LINK = Pattern.compile("\\[\\[([^|]+)(\\|.*)?]]");
  private static final String LIMIT = "---";
  private static final Fields NONE = new Fields(List.of(), 0);

  public record Field(String name, String value) {
  }

  public static Fields of(String text) {
    if (!text.startsWith(LIMIT)) {
      return NONE;
    }
    List<Field> fields = new ArrayList<>();
    int start = 0;
    while (start < text.length()) {
      int newline = text.indexOf('\n', start);
      int next = newline == -1 ? text.length() : newline + 1;
      String line = text.substring(start, next).strip();
      if (line.equals(LIMIT)) {
        if (start > 0) {
          return fields.isEmpty() ? NONE : new Fields(List.copyOf(fields), next);
        }
      } else if (!line.isEmpty()) {
        Matcher field = FIELD.matcher(line);
        if (start == 0 || !field.matches()) {
          return NONE;
        }
        fields.add(new Field(field.group(1).strip(), field.group(2) == null ? "" : field.group(2)));
      }
      start = next;
    }
    return NONE;
  }

  /**
   * Puts the fields on top of the text. Those without a value are left out, and those that the text already has at its top
   * are kept unless there is a new value.
   */
  public static String write(List<Field> fields, String text) {
    if (fields.isEmpty()) {
      return text;
    }
    Fields old = of(text);
    List<Field> all = new ArrayList<>(fields);
    old.all().stream().filter(field -> fields.stream().noneMatch(other -> other.name().equalsIgnoreCase(field.name()) && !other.value().isBlank()))
        .forEach(all::add);
    StringBuilder result = new StringBuilder();
    for (Field field : all) {
      String name = field.name().strip();
      if (NAME.matcher(name).matches() && !field.value().isBlank()) {
        result.append(name).append(": ").append(field.value().strip().replaceAll("\\s*\\R\\s*", " ")).append('\n');
      }
    }
    String below = text.substring(old.end());
    return result.isEmpty() ? below : LIMIT + '\n' + result + LIMIT + '\n' + below;
  }

  /** True if a field has this value, or a list like {@code [[Anna]], [[Ben|B]]} with it. */
  public boolean contains(String name, String wanted) {
    String text = wanted.strip();
    return all.stream().filter(field -> field.name().equalsIgnoreCase(name.strip())).anyMatch(field -> field.value().equalsIgnoreCase(text)
        || Arrays.stream(field.value().split(",")).anyMatch(part -> pageOf(part.strip()).equalsIgnoreCase(text)));
  }

  private static String pageOf(String link) {
    Matcher matcher = LINK.matcher(link);
    return matcher.matches() ? matcher.group(1).strip() : link;
  }

  /** The value of the first field with this name, in upper or lower case. */
  public Optional<String> get(String name) {
    return all.stream().filter(field -> field.name().equalsIgnoreCase(name)).map(Field::value).findFirst();
  }
}
