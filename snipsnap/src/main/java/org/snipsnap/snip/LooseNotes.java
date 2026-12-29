package org.snipsnap.snip;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Markdown;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Posts are quick notes. A note is loose until a page is based on it, which means that the page links to it. */
public class LooseNotes {
  private LooseNotes() {
  }

  /**
   * Reads all pages.
   *
   * @param drafts texts that may become pages, the notes they link to are not loose
   * @return the oldest first
   */
  public static List<Snip> find(SnipSpace space, Collection<String> drafts) {
    List<Snip> all = space.getAll();
    Set<String> used = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    for (Snip page : all) {
      if (PageStatus.isPossible(page.getName()) && page.getContent().contains("[[")) {
        used.addAll(Markdown.linkedPages(page.getContent()));
      }
    }
    drafts.forEach(draft -> used.addAll(Markdown.linkedPages(draft)));
    return all.stream().filter(note -> PageStatus.isPost(note.getName()) && !used.contains(note.getName()))
      .sorted(Comparator.comparing(Snip::getCTime, Comparator.nullsFirst(Comparator.naturalOrder())).thenComparing(Snip::getName)).toList();
  }
}
