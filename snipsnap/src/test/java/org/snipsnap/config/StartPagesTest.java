package org.snipsnap.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.commonmark.renderer.html.HtmlRenderer;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.snipsnap.render.Markdown;

/** The pages of a new installation can be read, and nothing of the old markup is left in them. */
class StartPagesTest {
  private static final String OLD_MARKUP = "(?s).*(__|\\\\\\\\|\\{(link|table|image|code|anchor)|(^|\n)1(\\.1)* ).*";

  @ParameterizedTest
  @ValueSource(strings = {"de", "en", "fr", "it", "nl", "sv", "zh_CN"})
  void pagesAreMarkdown(String language) throws Exception {
    try (InputStream in = getClass().getResourceAsStream("/i18n/snipsnap_" + language + ".snip")) {
      List<Element> snips = new SAXReader().read(in).getRootElement().elements("snip");
      assertTrue(snips.size() >= 9);
      for (Element snip : snips) {
        String content = snip.elementText("content");
        assertFalse(content.matches(OLD_MARKUP), snip.elementText("name") + ": " + content);
      }
      String help = snips.stream().filter(snip -> snip.elementText("name").equals("snipsnap-help")).findFirst().orElseThrow()
          .elementText("content");
      assertTrue(help.contains("| `` [[start]] `` | [[start]] |") && help.contains("{list-of-macros}"), help);
    }
    try (InputStream in = getClass().getResourceAsStream("/i18n/welcome_" + language + ".blog")) {
      String post = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      assertFalse(post.contains("\ufffd") || post.matches(OLD_MARKUP), post);
      assertTrue(HtmlRenderer.builder().build().render(Markdown.parse(post)).contains("<code>[[start]]</code>"), post);
    }
  }
}
