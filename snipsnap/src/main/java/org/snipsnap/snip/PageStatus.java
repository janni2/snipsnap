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
 * knows who said what. A page an AI agent has written on has the field {@code AI agent}, also after a person has checked it.
 *
 * @param note when and by whom, as it stands in the field
 * @param changedSince true if the page was changed on a later day than it was checked
 */
public record PageStatus(State state, String note, boolean changedSince) {
  /** BY_AGENT if nobody has checked the page since an AI agent has written on it. */
  public enum State {CHECKED, OUTDATED, BY_AGENT}

  private static final String CHECKED = "Checked";
  private static final String OUTDATED = "Outdated";
  private static final String AGENT = "AI agent";
  private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
  private static final Pattern POST = Pattern.compile(".*/\\d{4}-\\d{2}-\\d{2}/\\d+");

  /** Empty if nobody has said something about the page. */
  public static Optional<PageStatus> of(Snip snip) {
    Fields fields = Fields.of(snip.getContent());
    return value(fields, OUTDATED).map(note -> new PageStatus(State.OUTDATED, note, false))
        .or(() -> value(fields, CHECKED).map(note -> new PageStatus(State.CHECKED, note, isChangedAfter(snip, note))))
        .or(() -> value(fields, AGENT).map(note -> new PageStatus(State.BY_AGENT, note, false)));
  }

  public boolean isOutdated() {
    return state == State.OUTDATED;
  }

  public boolean isByAgent() {
    return state == State.BY_AGENT;
  }

  /** A type can have a field with this name, too. */
  private static Optional<String> value(Fields fields, String name) {
    return fields.get(name).filter(value -> !value.isBlank() && !value.equalsIgnoreCase("no"))
        .map(value -> value.replaceAll("\\[\\[([^\\[\\]|]+)(\\|[^\\[\\]]*)?]]", "$1"));
  }

  private static boolean isChangedAfter(Snip snip, String note) {
    Matcher date = DATE.matcher(note);
    return date.lookingAt() && snip.getMTime() != null
        && snip.getMTime().atZone(ZoneId.systemDefault()).toLocalDate().toString().compareTo(date.group()) > 0;
  }

  /** Posts and comments say what was true at their date, and pages with data for the program must not get fields. */
  public static boolean isPossible(Snip snip) {
    return !snip.isComment() && !snip.isWeblog() && isPossible(snip.getName())
        && snip.getLabels().getLabel("RenderEngine") == null && !snip.getContent().startsWith("BEGIN:VCALENDAR");
  }

  /** False for the names of posts, comments and the configuration, in upper or lower case like the names of all pages. */
  public static boolean isPossible(String name) {
    return !isPost(name) && !name.regionMatches(true, 0, "SnipSnap/", 0, 9) && !name.regionMatches(true, 0, "comment-", 0, 8);
  }

  public static boolean isPost(String name) {
    return POST.matcher(name).matches();
  }

  /** The text with the new status instead of the one before. */
  public static String mark(String content, boolean outdated, LocalDate date, String user) {
    return replace(content, List.of(CHECKED, OUTDATED), outdated ? OUTDATED : CHECKED, date, user);
  }

  /** The text of a new page by an AI agent, which cannot say itself that the page is checked. */
  public static String createByAgent(String content, LocalDate date, String user) {
    return replace(content, List.of(CHECKED, OUTDATED, AGENT), AGENT, date, user);
  }

  /** The text of a page with an addition by an AI agent. It has to be checked again, but an outdated page stays outdated. */
  public static String appendByAgent(String content, String addition, LocalDate date, String user) {
    return replace(content.stripTrailing() + "\n\n" + addition.strip(), List.of(CHECKED, AGENT), AGENT, date, user);
  }

  private static String replace(String content, List<String> names, String name, LocalDate date, String user) {
    Fields old = Fields.of(content);
    List<Field> fields = new ArrayList<>(old.all());
    fields.removeIf(field -> names.stream().anyMatch(field.name()::equalsIgnoreCase));
    fields.add(new Field(name, date + ", [[" + user + "]]"));
    // the text below can look like fields, but must not become some
    return Fields.write(fields, "") + content.substring(old.end());
  }
}
