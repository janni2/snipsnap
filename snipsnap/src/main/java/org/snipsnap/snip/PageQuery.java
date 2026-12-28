package org.snipsnap.snip;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.Fields;
import org.snipsnap.snip.PageType.Kind;

/**
 * Looks for the pages of a type.
 *
 * @param values what the fields have to contain, like Anna for the participants
 */
public record PageQuery(String type, Map<String, String> values) {
  public record Match(Snip page, Fields fields) {
  }

  /** Sorted by the first date of the type, the newest first, and by name. */
  public List<Match> find(SnipSpace space) {
    Optional<String> date = PageType.load(space, type).flatMap(found ->
        found.fields().stream().filter(field -> field.kind() == Kind.DATE).map(PageType.Field::name).findFirst());
    return space.getAll().stream().map(page -> new Match(page, Fields.of(page.getContent()))).filter(this::matches)
        .sorted(Comparator.comparing((Match match) -> date.flatMap(match.fields()::get).orElse("")).reversed()
            .thenComparing(match -> match.page().getName(), String.CASE_INSENSITIVE_ORDER))
        .toList();
  }

  private boolean matches(Match match) {
    return match.fields().get(PageType.FIELD).filter(type::equalsIgnoreCase).isPresent()
        && values.entrySet().stream().allMatch(value -> match.fields().contains(value.getKey(), value.getValue()));
  }
}
