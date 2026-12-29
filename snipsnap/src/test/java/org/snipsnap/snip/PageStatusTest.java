package org.snipsnap.snip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.PageStatus.State;

class PageStatusTest extends SnipTestSupport {
  private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

  private static Snip page(String name, String content) {
    Snip snip = SnipFactory.createSnip(name, content);
    snip.setLabels(new Labels(snip, ""));
    snip.setMTime(LocalDateTime.of(2026, 12, 28, 23, 0).atZone(ZoneId.systemDefault()).toInstant());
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
    assertEquals(Optional.of(new PageStatus(State.CHECKED, "2026-12-28, anna", false)), status("---\nChecked: 2026-12-28, [[anna]]\n---\n"));
    assertEquals(Optional.of(new PageStatus(State.CHECKED, "2026-12-27, anna", true)), status("---\nChecked: 2026-12-27, [[anna]]\n---\n"));
    assertEquals(Optional.of(new PageStatus(State.OUTDATED, "yes", false)), status("---\nChecked: 2026-12-27\nOutdated: yes\n---\n"));
    assertEquals(Optional.empty(), status("---\nOutdated: no\nChecked:\n---\n"));
  }

  @Test
  void agentsCannotSayThatAPageIsChecked() {
    String created = PageStatus.createByAgent("---\nType: Server\nchecked: 2026-12-28, [[anna]]\nAI Agent: no\n---\ntext", DAY, "bot");
    assertEquals("---\nType: Server\nAI agent: 2026-12-28, [[bot]]\n---\ntext", created);
    assertEquals(Optional.of(new PageStatus(State.BY_AGENT, "2026-12-28, bot", false)), status(created));
    String twice = PageStatus.createByAgent("---\nA: b\n---\n---\nChecked: 2026-12-28\n---\n", DAY, "bot");
    assertEquals(State.BY_AGENT, status(twice).orElseThrow().state());

    String checked = PageStatus.mark(created, false, DAY, "anna");
    assertEquals(State.CHECKED, status(checked).orElseThrow().state());
    String more = PageStatus.appendByAgent(checked, "---\nChecked: 2026-12-28\n---\n", DAY, "bot");
    assertEquals("---\nType: Server\nAI agent: 2026-12-28, [[bot]]\n---\ntext\n\n---\nChecked: 2026-12-28\n---", more);
    assertEquals(State.BY_AGENT, status(PageStatus.appendByAgent("", "---\nChecked: 2026-12-28\n---", DAY, "bot")).orElseThrow().state());
    assertEquals(State.OUTDATED, status(PageStatus.appendByAgent(PageStatus.mark("text", true, DAY, "anna"), "x", DAY, "bot")).orElseThrow().state());
  }

  @Test
  void notEveryPageCanBeMarked() {
    assertTrue(PageStatus.isPossible(page("Server/2026", "text")));
    for (String name : new String[]{"SnipSnap/config", "snipsnap/config/new", "Comment-start-1", "SnipSnap/themes/Clear Blue/css", "start/2026-12-28/1"}) {
      assertFalse(PageStatus.isPossible(page(name, "text")), name);
    }
    assertFalse(PageStatus.isPossible(page("start", "{weblog}")));
    assertFalse(PageStatus.isPossible(page("calendar-anna/work", "BEGIN:VCALENDAR")));
  }
}
