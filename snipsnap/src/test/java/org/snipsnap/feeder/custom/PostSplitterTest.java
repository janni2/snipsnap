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
    assertEntries("before\n# My *First*\none\n\nmore\r\n## Second ##\r\ntwo",
      "start/2026-12-27/1||before", "My First|my-first|one\n\nmore", "Second|second|two");
  }

  @Test
  void textStartsWithHeading() {
    assertEntries("Title\n===\ntext", "Title|title|text");
  }

  @Test
  void codeHasNoHeadings() {
    assertEntries("# Title\n```\n# comment\n```", "Title|title|```\n# comment\n```");
  }

  private static void assertEntries(String content, String... expected) {
    List<FeedEntry> entries = PostSplitter.split(new SnipImpl("start/2026-12-27/1", content));
    assertEquals(List.of(expected), entries.stream().map(e -> e.title() + "|" + e.anchor() + "|" + e.content()).toList());
  }
}
