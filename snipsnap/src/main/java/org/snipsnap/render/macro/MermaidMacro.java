package org.snipsnap.render.macro;

import org.radeox.macro.BaseMacro;
import org.radeox.macro.VerbatimMacro;
import org.radeox.macro.parameter.MacroParameter;
import org.radeox.util.Encoder;
import org.radeox.util.i18n.ResourceManager;

import java.io.IOException;
import java.io.Writer;

/**
 * Shows a diagram that is described in the language of Mermaid, see https://mermaid.js.org.
 * The page only contains the description, main.jsp has it drawn in the browser.
 */
public class MermaidMacro extends BaseMacro implements VerbatimMacro {
  public String getName() {
    return "mermaid";
  }

  public String getDescription() {
    return ResourceManager.getString("i18n.messages", "macro.mermaid.description");
  }

  public void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException {
    if (params.getContent() == null) {
      throw new IllegalArgumentException("needs a diagram between {mermaid} and {mermaid}");
    }
    writer.write("<pre class=\"mermaid\">");
    writer.write(hideFromFilters(Encoder.unescape(params.getContent()).strip()));
    writer.write("</pre>");
  }

  /** The filters that run after the macros must not find wiki syntax, not even at the beginning of a line. */
  private static String hideFromFilters(String text) {
    StringBuilder result = new StringBuilder();
    text.codePoints().forEach(c -> {
      if (Character.isLetterOrDigit(c) || c == ' ') {
        result.appendCodePoint(c);
      } else {
        result.append(Encoder.toEntity(c));
      }
    });
    return result.toString();
  }
}
