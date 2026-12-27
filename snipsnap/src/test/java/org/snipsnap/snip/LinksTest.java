package org.snipsnap.snip;

import java.net.URL;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinksTest {
  @Test
  void mostUsedLinkIsFirst() {
    Links links = new Links("http://a.com:8080/:1|http://b.com/:2");
    links.addLink("http://a.com:8080/");
    links.addLink("http://a.com:8080/");
    links.addLink("http://c.com/");
    assertEquals("http://a.com:8080/", links.iterator().next());
    assertEquals(3, links.getIntCount("http://a.com:8080/"));
    assertEquals(-1, links.getIntCount("http://d.com/"));
    assertEquals(3, new Links(links.toString()).getSize());
  }

  @Test
  void brokenLinkIsIgnoredWithoutTheOthers() {
    Links links = new Links("nothing|http://a.com/:x|http://b\u0001.com/:2|http://c.com/:4");
    assertEquals(2, links.getSize());
    assertEquals(1, links.getIntCount("http://a.com/"));
    assertEquals(4, new Links(links.toString()).getIntCount("http://c.com/"));
  }

  @Test
  void linksCanBeRemoved() {
    Links links = new Links("http://a.com/:1|http://b.com/:2");
    assertFalse(links.removeIf(url -> false));
    assertTrue(links.removeIf(url -> url.contains("a.com")));
    assertEquals("http://b.com/:2", links.toString());
    links.removeIf(url -> true);
    assertEquals("", links.toString());
  }

  @Test
  void blacklistKnowsHostsAndPatterns() throws Exception {
    List<Predicate<URL>> entries = ReferrerBlacklist.parse("# comment\r\n\r\n Spam.com \npattern:.*Casino\\d.*\npattern:(broken\n");
    assertEquals(2, entries.size(), "a broken pattern is ignored");
    assertTrue(entries.get(0).test(new URL("http://www.spam.com/page")));
    assertFalse(entries.get(0).test(new URL("http://example.com/spam.com")));
    assertTrue(entries.get(1).test(new URL("http://example.com/casino7")));
    assertFalse(entries.get(1).test(new URL("http://example.com/casino")));
  }
}
