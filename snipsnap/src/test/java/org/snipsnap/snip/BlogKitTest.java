package org.snipsnap.snip;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BlogKitTest {
  @Test
  public void testTitleAndTextCanBeSeparatedAgain() {
    String content = BlogKit.getContent("A (new) title", "first line\nsecond line");
    assertEquals("A (new) title", BlogKit.getTitle(content));
    assertEquals("first line\nsecond line", BlogKit.getText(content));
  }

  @Test
  public void testOtherHeadingsStayInTheText() {
    for (String content : new String[]{"just text", "## heading\ntext", "text\n# heading", "#tag", ""}) {
      assertEquals("", BlogKit.getTitle(content));
      assertEquals(content, BlogKit.getText(content));
    }
  }
}
