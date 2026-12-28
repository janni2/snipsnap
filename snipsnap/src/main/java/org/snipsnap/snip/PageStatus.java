package org.snipsnap.snip;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.render.Fields;
import org.snipsnap.render.Fields.Field;

/**
 * Says if readers can rely on a page. It is a field of the page like {@code Checked: 2026-12-28, [[anna]]}, so the history
 * knows who said what.
 *
 * @param note when and by whom, as it stands in the field
 * @param changedSince true if the page was changed on a later day than it was checked
 */
public record PageStatus(boolean outdated, String note, boolean changedSince) {
  private static final String CHECKED = "Checked";
  private static final String OUTDATED = "Outdated";
  private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
  private static final Pattern POST = Pattern.compile(".*/\\d{4}-\\d{2}-\\d{2}/\\d+");

  /** Empty if nobody has said something about the page. */
  public static Optional<PageStatus> of(Snip snip) {
    Fields fields = Fields.of(snip.getContent());
    return value(fields, OUTDATED).map(note -> new PageStatus(true, note, false))
        .or(() -> value(fields, CHECKED).map(note -> new PageStatus(false, note, isChangedAfter(snip, note))));
  }

  /** A type can have a field with this name, too. */
  private static Optional<String> value(Fields fields, String name) {
    return fields.get(name).filter(value -> !value.isBlank() && !value.equalsIgnoreCase("no"))
        .map(value -> value.replaceAll("\\[\\[([^\\[\\]|]+)(\\|[^\\[\\]]*)?]]", "$1"));
  }

  private static boolean isChangedAfter(Snip snip, String note) {
    Matcher date = DATE.matcher(note);
    return date.lookingAt() && snip.getMTime() != null
        && snip.getMTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString().compareTo(date.group()) > 0;
  }

  /** Posts and comments say what was true at their date, and pages with data for the program must not get fields. */
  public static boolean isPossible(Snip snip) {
    return !snip.isComment() && !snip.isWeblog() && !POST.matcher(snip.getName()).matches() && !snip.getName().startsWith("SnipSnap/")
        && snip.getLabels().getLabel("RenderEngine") == null && !snip.getContent().startsWith("BEGIN:VCALENDAR");
  }

  /** The text with the new status instead of the one before. */
  public static String mark(String content, boolean outdated, LocalDate date, String user) {
    Fields old = Fields.of(content);
    List<Field> fields = new ArrayList<>(old.all());
    fields.removeIf(field -> field.name().equalsIgnoreCase(CHECKED) || field.name().equalsIgnoreCase(OUTDATED));
    fields.add(new Field(outdated ? OUTDATED : CHECKED, date + ", [[" + user + "]]"));
    return Fields.write(fields, content.substring(old.end()));
  }
}
