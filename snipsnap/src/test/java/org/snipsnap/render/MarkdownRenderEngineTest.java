package org.snipsnap.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class MarkdownRenderEngineTest {
  private final ExampleEngine engine = new ExampleEngine();

  private void assertRendered(String html, String text) {
    assertEquals(html, engine.render(text).strip());
  }

  @Test
  void bracketsAndBracesStayText() {
    for (String text : new String[]{"a[0] [x] [[]] [[ ]] [[|x]] [[open", "{ a } {} {a b} {open", "[[a]b]", "{:x}"}) {
      assertRendered("<p>" + text + "</p>", text);
    }
  }

  @Test
  void codeAndEscapedSignsAreLeftAlone() {
    assertRendered("<p><code>[[Recipes]] {greet:Ben}</code> [[Recipes]] {greet:Ben}</p>", "`[[Recipes]] {greet:Ben}` \\[[Recipes]] \\{greet:Ben}");
  }

  @Test
  void linkInATable() {
    assertTrue(engine.render("|a|\n|-|\n|[[Recipes\\|cook]]|").contains("<td><a href=\"/space/Recipes\">cook</a></td>"));
  }

  @Test
  void linkWithHashAtTheEnd() {
    assertRendered("<p>[create C#]</p>", "[[C#]]");
  }

  @Test
  void nothingCanBecomeATag() {
    String attack = "<script>alert(1)</script>";
    for (String text : new String[]{attack, "{greet:" + attack + "}", "{nobody:" + attack + "}", "{!" + attack + "}",
        "```\n" + attack + "\n```", "```java\n" + attack + "\n```", "```xml\n" + attack + "\n```", "```mermaid\n" + attack + "\n```",
        "![" + attack + "](https://example.org/x.png)", "![" + attack + "](x.png \"" + attack + "\")"}) {
      assertFalse(engine.render(text).contains("<script"), text);
    }
    assertRendered("<p><img src=\"/space/Example/x%20&#34;onload=&#34;y\" alt=\"&#34;\"/></p>", "![\"](<x \"onload=\"y>)");
  }

  @Test
  void linksOnlyGoToPagesAndMail() {
    for (String address : new String[]{"javascript:alert(1)", "JaVaScRiPt:alert(1)", "&#106;avascript:alert(1)", "data:text/html,x", "file:///etc/passwd"}) {
      assertRendered("<p><a rel=\"nofollow\" href=\"\">x</a></p>", "[x](" + address + ")");
    }
    assertRendered("<p><a rel=\"nofollow\" href=\"mailto:ben@example.org\">x</a></p>", "[x](mailto:ben@example.org)");
    assertRendered("<p><a rel=\"nofollow\" href=\"/space/start\">x</a></p>", "[x](/space/start)");
  }

  @Test
  void manyBracesAreReadOnce() {
    String braces = "{".repeat(200_000);
    assertTimeout(Duration.ofSeconds(5), () -> assertRendered("<p>" + braces + "}</p>", braces + "}"));
    assertRendered("<p>{a Hello Ben</p>", "{a {greet:Ben}");
  }

  @Test
  void macrosInAListAndAcrossLines() {
    assertRendered("<ul>\n<li>\nHello Ben\n</li>\n</ul>", "- {greet:Ben}");
    assertRendered("Hello Ben\nHello Anna", "{greet:Ben}\n{greet:Anna}");
  }

  @Test
  void missingPageAndParameter() {
    assertRendered("Missing not found.", "{!Missing}");
    assertRendered("<p>x</p>", "x{$unknown}");
  }

  @Test
  void imageThatMustNotBeShown() {
    assertRendered("<p>a cake</p>", "![a *cake*](https://example.org/cake.png)");
  }

  @Test
  void colouredCode() {
    assertRendered("<div class=\"code\"><pre><span class=\"xml-tag\">&#60;a b=<span class=\"xml-quote\">\"c\"</span>&#62;</span>&amp;amp;\n</pre></div>",
        "```xml\n<a b=\"c\">&amp;\n```");
    assertRendered("<div class=\"code\"><pre>a &lt; b\n</pre></div>", "    a < b");
  }

  @Test
  void listOfMacros() {
    assertTrue(engine.render("{list-of-macros}").contains("<td>greet</td>"));
  }
}
