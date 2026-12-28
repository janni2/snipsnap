package org.snipsnap.render.macro;

import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Fields;
import org.snipsnap.snip.PageQuery;
import org.snipsnap.snip.PageQuery.Match;
import org.snipsnap.snip.PageType;
import org.snipsnap.snip.SnipFormatter;
import org.snipsnap.util.ResourceManager;

/** Shows all pages of a type as a table with their fields. */
public class PagesMacro extends Macro {
  private final SnipSpace space;

  public PagesMacro(SnipSpace space) {
    this.space = space;
  }

  public String getName() {
    return "pages";
  }

  public String getDescription() {
    return message("macro.pages.description");
  }

  public String[] getParamDescription() {
    return message("macro.pages.params").split(";");
  }

  public void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException {
    String type = params.get(0);
    if (type == null || type.isBlank()) {
      throw new IllegalArgumentException(message("macro.pages.missing"));
    }
    List<Match> pages = new PageQuery(type.strip(), params.getNamed()).find(space);
    if (pages.isEmpty()) {
      writer.write(message("macro.search.notfound"));
      return;
    }
    List<String> names = PageType.load(space, type.strip()).map(found -> found.fields().stream().map(PageType.Field::name).toList())
        .filter(found -> !found.isEmpty()).orElseGet(() -> usedNames(pages));
    StringBuilder table = new StringBuilder(row(Stream.concat(Stream.of(message("macro.pages.page")), names.stream())));
    table.append("|-".repeat(names.size() + 1)).append("|\n");
    for (Match match : pages) {
      table.append(row(Stream.concat(Stream.of("[[" + match.page().getName() + "]]"),
          names.stream().map(name -> match.fields().get(name).orElse("")))));
    }
    writer.write(SnipFormatter.wikiToXML(params.getContext().getSnip(), table.toString()));
  }

  private static List<String> usedNames(List<Match> pages) {
    return pages.stream().flatMap(match -> match.fields().all().stream()).map(Fields.Field::name)
        .filter(name -> !name.equalsIgnoreCase(PageType.FIELD)).distinct().toList();
  }

  /** Without macros, one of them could list the same pages again. */
  private static String row(Stream<String> cells) {
    return cells.map(cell -> cell.replace("|", "\\|").replace("{", "&#123;")).collect(Collectors.joining(" | ", "| ", " |\n"));
  }

  private static String message(String key) {
    return ResourceManager.getString("i18n.messages", key);
  }
}
