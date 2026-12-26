package org.snipsnap.render.macro.code;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class Java2HtmlCodeFilterTest {
  @Test
  public void testKeywordsTypesAndNumbers() {
    assertEquals("<font color=\"#0000c0\">final </font><font color=\"#c00000\">int </font>"
        + "<font color=\"#000000\">x1 = </font><font color=\"#990000\">0x1F</font><font color=\"#000000\">;</font>",
        filter("final int x1 = 0x1F;"));
  }

  @Test
  public void testStringsHideCommentsAndQuotes() {
    assertEquals("<font color=\"#990000\">&quot;a \\&quot; // b&quot;</font><font color=\"#000000\"> + </font>"
        + "<font color=\"#990000\">'\\''</font><font color=\"#000000\">;</font>", filter("\"a \\\" // b\" + '\\'';"));
  }

  @Test
  public void testComments() {
    assertEquals("<font color=\"#008000\">/** an int\n * </font><font color=\"#005500\">@param</font>"
        + "<font color=\"#008000\"> x if */\n</font><font color=\"#000000\">f(); </font>"
        + "<font color=\"#008000\">// &lt;b&gt; &amp;</font>", filter("/** an int\n * @param x if */\nf(); // <b> &"));
  }

  @Test
  public void testUnfinishedCode() {
    assertEquals("", filter(""));
    assertEquals("  ", filter("\t"));
    assertEquals("<font color=\"#008000\">/* open</font>", filter("/* open"));
    assertEquals("<font color=\"#990000\">&quot;open</font>", filter("\"open"));
  }

  private String filter(String code) {
    return new Java2HtmlCodeFilter().filter(code, null);
  }
}
