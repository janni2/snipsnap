package org.snipsnap.feeder;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.SnipFormatter;

/**
 * An entry of a feed, a snip or a part of it.
 *
 * @param anchor the place in the snip, empty for the beginning
 * @param content the text of the part, null for the whole snip
 */
public record FeedEntry(Snip snip, String title, String anchor, String content) {
  public static FeedEntry of(Snip snip) {
    return new FeedEntry(snip, snip.getTitle(), "", null);
  }

  /** The address below /space/. */
  public String path() {
    return snip.getNameEncoded() + (anchor.isEmpty() ? "" : "#" + anchor.replace(' ', '_'));
  }

  public String html() {
    return null == content ? snip.getXMLContent() : SnipFormatter.toXML(snip, content);
  }
}
