package org.snipsnap.snip;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.label.Labels;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpkeepTest extends SnipTestSupport {
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);
  private final List<Snip> pages = new ArrayList<>();

  private void add(String name, String day, String content) {
    Snip snip = SnipFactory.createSnip(name, content);
    snip.setLabels(new Labels(snip, ""));
    snip.setCUser("anna");
    snip.setMTime(LocalDate.parse(day).atStartOfDay(ZoneId.systemDefault()).toInstant());
    pages.add(snip);
  }

  private List<String> find(int days) {
    SnipSpace space = (SnipSpace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{SnipSpace.class},
      (proxy, method, arguments) -> pages);
    return Upkeep.find(space, "start", TODAY, days).stream().map(upkeep -> upkeep.page().getName() + " " + upkeep.reasons() + " " + upkeep.since()).toList();
  }

  @Test
  void theMostUrgentPagesComeFirst() {
    add("start", "2020-01-01", "[[Good]] [[good two]] [[Old]] [[Older]] [[Checked]] [[Agent]] [[Bad date]]");
    add("Good", "2026-12-01", "text");
    add("Good two", "2026-07-02", "exactly 180 days");
    add("Old", "2026-07-01", "text");
    add("Older", "2025-01-01", "---\nChecked: 2025-02-01, [[anna]]\n---\n");
    add("Checked", "2025-01-01", "---\nChecked: 2026-12-01, [[anna]]\n---\n");
    add("Bad date", "2026-12-01", "---\nChecked: 2026-13-01\n---\n");
    add("Agent", "2026-12-28", "---\nAI agent: 2026-12-28, [[bot]]\n---\n");
    add("Alone", "2026-12-01", "[[Alone]]");
    add("Wrong", "2020-01-01", "---\nOutdated: 2020-01-01\n---\n");
    assertEquals(List.of("Wrong [OUTDATED, UNLINKED] 2020-01-01", "Agent [BY_AGENT] 2026-12-28", "Older [OLD] 2025-02-01",
      "Old [OLD] 2026-07-01", "Alone [UNLINKED] 2026-12-01"), find(180));
    assertEquals(List.of("Wrong [OUTDATED, UNLINKED] 2020-01-01", "Agent [BY_AGENT] 2026-12-28", "Alone [UNLINKED] 2026-12-01"), find(1000));
  }

  @Test
  void aListOfItsTypeLeadsToAPage() {
    add("start", "2026-12-01", "{pages: meeting|State=done}");
    add("Monday", "2026-12-01", "---\nType: Meeting\n---\n");
    add("heron", "2026-12-01", "---\nType: Server\n---\n");
    assertEquals(List.of("heron [UNLINKED] 2026-12-01"), find(180));
  }

  @Test
  void onlyKnowledgeGetsOld() {
    for (String name : new String[]{"start", "start/2020-01-01/1", "comment-start-1", "SnipSnap/config", "snipsnap-help", "SnipSnap", "Type/Meeting", "anna"}) {
      add(name, "2020-01-01", "text");
    }
    assertEquals(List.of(), find(180));
  }
}
