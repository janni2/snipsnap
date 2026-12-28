package org.snipsnap.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.commonmark.node.Heading;
import org.junit.jupiter.api.Test;
import org.snipsnap.render.Fields.Field;

class FieldsTest {
  private static final String MEETING = "---\nType: Meeting\nTime: 10:30\n\nState:\n---\n# Decisions\n";

  @Test
  void fieldsAndText() {
    Fields fields = Fields.of(MEETING);
    assertEquals(List.of(new Field("Type", "Meeting"), new Field("Time", "10:30"), new Field("State", "")), fields.all());
    assertEquals("# Decisions\n", MEETING.substring(fields.end()));
    assertEquals(Optional.of("Meeting"), fields.get("type"));
    assertEquals(Optional.empty(), fields.get("Date"));
  }

  @Test
  void linesOfABrowser() {
    String text = MEETING.replace("\n", "\r\n");
    assertEquals(Fields.of(MEETING).all(), Fields.of(text).all());
    assertEquals("# Decisions\r\n", text.substring(Fields.of(text).end()));
  }

  @Test
  void nothingBelow() {
    String text = "---\nA: b\n---";
    assertEquals(text.length(), Fields.of(text).end());
  }

  @Test
  void written() {
    List<Field> fields = List.of(new Field("Type", "Meeting"), new Field("Empty", " "), new Field("a:b", "x"), new Field("State", "a\r\nb"));
    assertEquals("---\nType: Meeting\nState: a b\n---\ntext", Fields.write(fields, "text"));
    assertEquals("---\nType: Meeting\nState: a b\nTime: 10:30\n---\n# Decisions\n", Fields.write(fields, MEETING));
    assertEquals("text", Fields.write(List.of(new Field("Type", "")), "text"));
    assertEquals(MEETING, Fields.write(List.of(), MEETING));
  }

  @Test
  void otherTextStaysText() {
    for (String text : new String[]{"", "---", "---\n---", "---\nA: b", "---\nA: b\nsome text\n---\n", "---\nhttp://example.org\n---",
        "----\nA: b\n---", "--- x\nA: b\n---", "\n---\nA: b\n---", "A: b\n---\n", "---\n: b\n---"}) {
      assertEquals(new Fields(List.of(), 0), Fields.of(text), text);
    }
  }

  @Test
  void valuesAreOneLineOfMarkup() {
    ExampleEngine engine = new ExampleEngine();
    String html = engine.render("---\nA: 1. May\nB: # x\nC: {greet:Ben}\nD: **b** <i>\n<u>: [x]: y\n---\ntext");
    for (String row : new String[]{"<th>A</th><td>1. May</td>", "<th>B</th><td># x</td>", "<th>C</th><td>Hello Ben</td>",
        "<th>D</th><td><strong>b</strong> &lt;i&gt;</td>", "<th>&lt;u&gt;</th><td>[x]: y</td>", "</table>\n<p>text</p>"}) {
      assertTrue(html.contains(row), html);
    }
    assertFalse(html.contains("<hr"));
  }

  @Test
  void nodesKnowTheirPlace() {
    Heading heading = (Heading) Markdown.parse(MEETING).getLastChild();
    assertEquals(MEETING.indexOf('#'), heading.getSourceSpans().getFirst().getInputIndex());
  }
}
