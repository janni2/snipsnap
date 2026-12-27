package org.snipsnap.render.code;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Puts what a regular expression finds into a {@code span}. */
abstract class RegexCodeFormatter implements SourceCodeFormatter {
  private final String name;
  private final Map<Pattern, String> styles = new LinkedHashMap<>();

  RegexCodeFormatter(String name) {
    this.name = name;
    // has to be the first, as the spans contain quotes
    add("\"([^\"\\\\]|\\\\.)*\"", "quote");
  }

  final void add(String regex, String style) {
    styles.put(Pattern.compile(regex), "<span class=\"" + name + "-" + style + "\">$0</span>");
  }

  public String getName() {
    return name;
  }

  public String format(String code) {
    String result = code.replace("&", "&amp;").replace("<", "&#60;").replace(">", "&#62;");
    for (Map.Entry<Pattern, String> style : styles.entrySet()) {
      result = style.getKey().matcher(result).replaceAll(style.getValue());
    }
    return result;
  }
}
