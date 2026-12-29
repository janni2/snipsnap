package org.snipsnap.versioning;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LineDiffTest {
  @Test
  public void testSameText() {
    assertEquals(List.of(), diff("one\ntwo", "one\ntwo"));
    assertEquals(List.of(), diff("", ""));
  }

  @Test
  public void testLineEndsOfWindowsAreNoChange() {
    assertEquals(List.of(), diff("one\r\n\r\ntwo\r\n", "one\n\ntwo"));
  }

  @Test
  public void testAddedAndRemovedLines() {
    assertEquals(List.of("INSERT 2 new"), diff("one\ntwo", "one\nnew\ntwo"));
    assertEquals(List.of("DELETE 2 two"), diff("one\ntwo\nthree", "one\nthree"));
    assertEquals(List.of("INSERT 1 one|two"), diff("", "one\ntwo"));
  }

  @Test
  public void testSeveralChanges() {
    assertEquals(List.of("CHANGE 2 old|new", "CHANGE 4 old2|new2"),
                 diff("start\nold\nmiddle\nold2\nend", "start\nnew\nmiddle\nnew2\nend"));
  }

  @Test
  public void testOldAndNewLinesOfAChange() {
    ChangeInfo change = LineDiff.compare("start\nold\nend", "start\nnew\nnewer\nend").get(0);
    assertEquals(List.of("old"), change.getOldLines());
    assertEquals(List.of("new", "newer"), change.getNewLines());
    assertEquals(List.of("old"), LineDiff.compare("a\nold", "a").get(0).getOldLines());
  }

  /** Lines of earlier comparisons were remembered, everything between two changes was a change too. */
  @Test
  public void testComparisonsDoNotInfluenceEachOther() {
    testSeveralChanges();
    testSeveralChanges();
  }

  @Test
  public void testMovedBlock() {
    assertEquals(List.of("MOVE 4>1 four"), diff("one\ntwo\nthree\nfour", "four\none\ntwo\nthree"));
  }

  @Test
  public void testEmptyLinesAreCounted() {
    assertEquals(List.of("INSERT 4 new"), diff("one\n\ntwo\nthree", "one\n\ntwo\nnew\nthree"));
  }

  @Test
  public void testRepeatedLines() {
    assertEquals(List.of("INSERT 3 a"), diff("a\na\nb", "a\na\na\nb"));
  }

  private static List<String> diff(String oldText, String newText) {
    return LineDiff.compare(oldText, newText).stream()
      .map(change -> change.getType() + " " + change.getFrom()
        + (ChangeInfo.MOVE.equals(change.getType()) ? ">" + change.getTo() : "")
        + " " + String.join("|", change.getLines()))
      .toList();
  }
}
