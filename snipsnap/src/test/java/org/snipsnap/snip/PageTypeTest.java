package org.snipsnap.snip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.snipsnap.snip.PageType.Field;
import org.snipsnap.snip.PageType.Kind;

class PageTypeTest {
  private static final String MEETING = """
    What we talk about.

    | Field        | Kind   | Details                 |
    |--------------|--------|-------------------------|
    | Date         | date   | required                |
    | Participants | pages  | Person                  |
    | State        | choice | planned, done, required |
    | Public       | yes/no |                         |
    | Note         | poem   |                         |
    | Short        |
    | Type         | text   |                         |
    |              | text   |                         |

    ## Decisions
    """;

  @Test
  void tableAndTemplate() {
    PageType type = PageType.of("Meeting", MEETING);
    assertEquals(List.of(
        new Field("Date", Kind.DATE, true, List.of()),
        new Field("Participants", Kind.PAGES, false, List.of("Person")),
        new Field("State", Kind.CHOICE, true, List.of("planned", "done")),
        new Field("Public", Kind.YES_NO, false, List.of("yes", "no")),
        new Field("Note", Kind.TEXT, false, List.of()),
        new Field("Short", Kind.TEXT, false, List.of())), type.fields());
    assertEquals("## Decisions\n", type.template());
    assertEquals("## Decisions\r\n", PageType.of("Meeting", MEETING.replace("\n", "\r\n")).template());
  }

  @Test
  void withoutTableAllIsTemplate() {
    assertEquals(new PageType("Note", List.of(), "# Idea"), PageType.of("Note", "# Idea"));
  }

  @Test
  void onlyATable() {
    PageType type = PageType.of("X", "|a|\n|-|\n|b|");
    assertEquals(List.of(new Field("b", Kind.TEXT, false, List.of())), type.fields());
    assertEquals("", type.template());
  }

  @Test
  void hints() {
    assertHints(new Field("x", Kind.DATE, true, List.of()), "date", "tomorrow", "2026-13-01", "28.12.2026");
    assertHints(new Field("x", Kind.NUMBER, true, List.of()), "number", "1,5", "x");
    assertHints(new Field("x", Kind.CHOICE, true, List.of("a")), "choice", "b");
    assertHints(new Field("x", Kind.TEXT, true, List.of()), "required", "", " ");
    assertHints(new Field("x", Kind.DATE, false, List.of()), null, "", "2026-12-28");
    assertHints(new Field("x", Kind.NUMBER, false, List.of()), null, "-1.5", "42");
  }

  private static void assertHints(Field field, String hint, String... values) {
    for (String value : values) {
      assertEquals(Optional.ofNullable(hint), field.check(value), value);
    }
  }
}
