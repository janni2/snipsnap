package org.snipsnap.feeder.custom;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.snipsnap.feeder.FeedEntry;
import org.snipsnap.snip.SnipImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PostSplitterTest {
  @Test
  void postWithoutHeadingIsOneEntry() {
    assertEntries("just text", "start/2026-12-27/1||just text");
  }

  @Test
  void everyHeadingStartsAnEntry() {
    assertEntries("before\n1 First {anchor:my place}\none\n1.1 Second\ntwo",
      "start/2026-12-27/1||before", "First|my place|one", "Second||two");
  }

  @Test
  void textStartsWithHeading() {
    assertEntries("1 Title\ntext", "Title||text");
  }

  @Test
  void anchorWithoutEndIsPartOfTheTitle() {
    assertEntries("1 Title {anchor:x\ntext", "Title {anchor:x||text");
  }

  private static void assertEntries(String content, String... expected) {
    List<FeedEntry> entries = PostSplitter.split(new SnipImpl("start/2026-12-27/1", content));
    assertEquals(List.of(expected), entries.stream().map(e -> e.title() + "|" + e.anchor() + "|" + e.content()).toList());
  }
}
