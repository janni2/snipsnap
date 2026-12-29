package org.snipsnap.render.macro;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.Upkeep;
import org.snipsnap.util.Encoder;
import org.snipsnap.util.ResourceManager;

import java.io.IOException;
import java.io.Writer;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Lists the pages somebody should look after. */
public class UpkeepMacro extends Macro {
  /** Nobody works through more at once. */
  private static final int SHOWN = 100;

  private final SnipSpace space;
  private final Configuration config;

  public UpkeepMacro(SnipSpace space, Configuration config) {
    this.space = space;
    this.config = config;
  }

  public String getName() {
    return "upkeep";
  }

  public String getDescription() {
    return message("description");
  }

  public String[] getParamDescription() {
    return message("params").split(";");
  }

  public void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException {
    int days = days(params.get("days", 0));
    List<Upkeep> found = Upkeep.find(space, config.getStartSnip(), LocalDate.now(), days);
    if (found.isEmpty()) {
      writer.write(message("nothing"));
      return;
    }
    writer.write("<p>" + Encoder.escape(MessageFormat.format(message("intro"), found.size(), days)));
    if (found.size() > SHOWN) {
      writer.write(" " + Encoder.escape(MessageFormat.format(message("first"), SHOWN)));
    }
    writer.write("</p><table class=\"wiki-table\"><thead>" + row("th", Stream.of("page", "reason", "since").map(UpkeepMacro::escaped)) + "</thead><tbody>");
    for (Upkeep upkeep : found.subList(0, Math.min(SHOWN, found.size()))) {
      writer.write(row("td", Stream.of(SnipLink.createLink(upkeep.page().getName()),
        upkeep.reasons().stream().map(reason -> escaped(reason.name().toLowerCase(Locale.ROOT))).collect(Collectors.joining(", ")),
        upkeep.since().toString())));
    }
    writer.write("</tbody></table>");
  }

  private static String row(String cell, Stream<String> values) {
    return values.map(value -> "<" + cell + ">" + value + "</" + cell + ">").collect(Collectors.joining("", "<tr>", "</tr>"));
  }

  private static String escaped(String key) {
    return Encoder.escape(message(key));
  }

  private static int days(String text) {
    if (text == null || text.isBlank()) {
      return Upkeep.DAYS;
    }
    if (!text.strip().matches("\\d{1,5}")) {
      throw new IllegalArgumentException(message("days"));
    }
    return Integer.parseInt(text.strip());
  }

  private static String message(String key) {
    return ResourceManager.getString("i18n.messages", "macro.upkeep." + key);
  }
}
