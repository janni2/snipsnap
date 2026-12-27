package org.snipsnap.feeder.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.feeder.FeedEntry;

/** A post can consist of several parts, each starts with a heading like "1 Title {anchor:name}". */
final class PostSplitter {
  private static final Pattern HEADING =
    Pattern.compile("^[\\p{Space}]*(1(\\.1)*)[\\p{Space}]+(.*?)$", Pattern.DOTALL | Pattern.MULTILINE);
  private static final String ANCHOR = "{anchor:";

  private PostSplitter() {
  }

  static List<FeedEntry> split(Snip post) {
    List<FeedEntry> entries = new ArrayList<>();
    String content = post.getContent();
    String title = "";
    int start = 0;
    Matcher heading = HEADING.matcher(content);
    while (heading.find()) {
      String part = content.substring(start, heading.start()).trim();
      if (!title.isEmpty() || !part.isEmpty()) {
        entries.add(entry(post, title, part));
      }
      title = heading.group(3).trim();
      start = heading.end();
    }
    entries.add(entry(post, title, content.substring(start).trim()));
    return entries;
  }

  private static FeedEntry entry(Snip post, String title, String content) {
    if (title.isEmpty()) {
      return new FeedEntry(post, post.getName(), "", content);
    }
    int anchor = title.indexOf(ANCHOR);
    int end = title.indexOf('}', anchor);
    if (anchor == -1 || end == -1) {
      return new FeedEntry(post, title, "", content);
    }
    return new FeedEntry(post, title.substring(0, anchor).trim(), title.substring(anchor + ANCHOR.length(), end), content);
  }
}
