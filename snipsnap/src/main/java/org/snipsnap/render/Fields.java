package org.snipsnap.render;

import java.util.ArrayList;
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

  /** The value of the first field with this name, in upper or lower case. */
  public Optional<String> get(String name) {
    return all.stream().filter(field -> field.name().equalsIgnoreCase(name)).map(Field::value).findFirst();
  }
}
