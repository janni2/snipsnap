package org.snipsnap.snip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;

class PageStatusTest extends SnipTestSupport {
  private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

  private static Snip page(String name, String content) {
    Snip snip = SnipFactory.createSnip(name, content);
    snip.setLabels(new Labels(snip, ""));
    snip.setMTime(Timestamp.valueOf(LocalDateTime.of(2026, 12, 28, 23, 0)));
    return snip;
  }

  private static Optional<PageStatus> status(String content) {
    return PageStatus.of(page("Page", content));
  }

  @Test
  void onlyTheLastMarkCounts() {
    String checked = PageStatus.mark("text", false, DAY, "anna");
    assertEquals("---\nChecked: 2026-12-28, [[anna]]\n---\ntext", checked);
    assertEquals("---\nOutdated: 2026-12-28, [[ben]]\n---\ntext", PageStatus.mark(checked, true, DAY, "ben"));
    assertEquals("---\nType: Server\nState: on\nChecked: 2026-12-28, [[anna]]\n---\ntext",
        PageStatus.mark("---\nType: Server\noutdated: x\nState: on\n---\ntext", false, DAY, "anna"));
  }

  @Test
  void status() {
    assertEquals(Optional.empty(), status("text"));
    assertEquals(Optional.of(new PageStatus(false, "2026-12-28, anna", false)), status("---\nChecked: 2026-12-28, [[anna]]\n---\n"));
    assertEquals(Optional.of(new PageStatus(false, "2026-12-27, anna", true)), status("---\nChecked: 2026-12-27, [[anna]]\n---\n"));
    assertEquals(Optional.of(new PageStatus(true, "yes", false)), status("---\nChecked: 2026-12-27\nOutdated: yes\n---\n"));
    assertEquals(Optional.empty(), status("---\nOutdated: no\nChecked:\n---\n"));
  }

  @Test
  void notEveryPageCanBeMarked() {
    assertTrue(PageStatus.isPossible(page("Server/2026", "text")));
    for (String name : new String[]{"SnipSnap/config", "SnipSnap/themes/Clear Blue/css", "start/2026-12-28/1"}) {
      assertFalse(PageStatus.isPossible(page(name, "text")), name);
    }
    assertFalse(PageStatus.isPossible(page("start", "{weblog}")));
    assertFalse(PageStatus.isPossible(page("calendar-anna/work", "BEGIN:VCALENDAR")));
  }
}
