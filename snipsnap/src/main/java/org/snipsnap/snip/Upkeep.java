package org.snipsnap.snip;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Markdown;
import org.snipsnap.render.Fields;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A page somebody should look after, and why. Knowledge that grows by itself gets old by itself, too.
 *
 * @param since the last day somebody wrote on the page or checked it
 */
public record Upkeep(Snip page, List<Reason> reasons, LocalDate since) {
  /** The most urgent first. */
  public enum Reason {OUTDATED, BY_AGENT, OLD, UNLINKED}

  /** Nobody has to look at a page more often than twice a year. */
  public static final int DAYS = 180;

  private static final Pattern LIST_OF_TYPE = Pattern.compile("\\{pages:\\s*([^|}]+)");
  private static final Pattern DATE = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})(?!\\d).*", Pattern.DOTALL);

  /**
   * Reads all pages. The most urgent come first, and among them those nobody has looked at for the longest time.
   *
   * @param startPage is found without a link
   * @param days      after this time without a change or a check a page is old
   */
  public static List<Upkeep> find(SnipSpace space, String startPage, LocalDate today, int days) {
    List<Snip> all = space.getAll();
    Set<String> linked = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    Set<String> listedTypes = new HashSet<>();
    for (Snip page : all) {
      String content = page.getContent();
      if (content.contains("[[")) {
        Set<String> links = Markdown.linkedPages(content);
        links.removeIf(page.getName()::equalsIgnoreCase);
        linked.addAll(links);
      }
      LIST_OF_TYPE.matcher(content).results().forEach(list -> listedTypes.add(key(list.group(1))));
    }
    return all.stream().filter(page -> isKnowledge(page) && !page.getName().equalsIgnoreCase(startPage)).map(page -> {
      boolean found = linked.contains(page.getName())
          || Fields.of(page.getContent()).get(PageType.FIELD).map(Upkeep::key).filter(listedTypes::contains).isPresent();
      return of(page, found, today.minusDays(days));
    }).filter(upkeep -> !upkeep.reasons().isEmpty())
        .sorted(Comparator.comparing((Upkeep upkeep) -> upkeep.reasons().get(0)).thenComparing(Upkeep::since)
            .thenComparing(upkeep -> upkeep.page().getName(), String.CASE_INSENSITIVE_ORDER))
        .toList();
  }

  private static Upkeep of(Snip page, boolean linked, LocalDate old) {
    PageStatus status = PageStatus.of(page).orElse(null);
    LocalDate since = lastLook(page, status);
    List<Reason> reasons = new ArrayList<>();
    if (status != null && status.isOutdated()) {
      reasons.add(Reason.OUTDATED);
    } else {
      if (status != null && status.isByAgent()) {
        reasons.add(Reason.BY_AGENT);
      }
      if (since.isBefore(old)) {
        reasons.add(Reason.OLD);
      }
    }
    if (!linked) {
      reasons.add(Reason.UNLINKED);
    }
    return new Upkeep(page, reasons, since);
  }

  /** Not the pages that belong to the program, describe a type or are the home of a user. */
  private static boolean isKnowledge(Snip page) {
    String name = page.getName();
    return PageStatus.isPossible(page) && !name.regionMatches(true, 0, "snipsnap-", 0, 9)
        && !name.regionMatches(true, 0, "Type/", 0, 5) && !name.equalsIgnoreCase("SnipSnap") && !name.equalsIgnoreCase(page.getCUser());
  }

  private static LocalDate lastLook(Snip page, PageStatus status) {
    LocalDate changed = page.getMTime() == null ? LocalDate.EPOCH : page.getMTime().atZone(ZoneId.systemDefault()).toLocalDate();
    if (status == null || status.state() != PageStatus.State.CHECKED) {
      return changed;
    }
    Matcher date = DATE.matcher(status.note());
    try {
      LocalDate checked = date.matches() ? LocalDate.parse(date.group(1)) : changed;
      return checked.isAfter(changed) ? checked : changed;
    } catch (DateTimeParseException e) { // like 2026-13-01
      return changed;
    }
  }

  private static String key(String type) {
    return type.strip().toLowerCase(Locale.ROOT);
  }
}
