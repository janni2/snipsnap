package org.snipsnap.feeder.custom;

import org.commonmark.node.Heading;
import org.commonmark.node.Node;
import org.snipsnap.render.Markdown;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.feeder.FeedEntry;

import java.util.ArrayList;
import java.util.List;

/** A post can consist of several parts, each starts with a heading. */
final class PostSplitter {
  private PostSplitter() {
  }

  static List<FeedEntry> split(Snip post) {
    List<FeedEntry> entries = new ArrayList<>();
    String content = post.getContent();
    Heading heading = null;
    int start = 0;
    for (Node node = Markdown.parse(content).getFirstChild(); node != null; node = node.getNext()) {
      if (node instanceof Heading next) {
        String part = content.substring(start, next.getSourceSpans().getFirst().getInputIndex()).trim();
        if (heading != null || !part.isEmpty()) {
          entries.add(entry(post, heading, part));
        }
        heading = next;
        var end = next.getSourceSpans().getLast();
        start = end.getInputIndex() + end.getLength();
      }
    }
    entries.add(entry(post, heading, content.substring(start).trim()));
    return entries;
  }

  private static FeedEntry entry(Snip post, Heading heading, String content) {
    String title = heading == null ? "" : Markdown.textOf(heading).trim();
    return title.isEmpty() ? new FeedEntry(post, post.getName(), "", content)
        : new FeedEntry(post, title, Markdown.headingId(title), content);
  }
}
