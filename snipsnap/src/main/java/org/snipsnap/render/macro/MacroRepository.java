package org.snipsnap.render.macro;

import org.snipsnap.container.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All macros listed in META-INF/services/org.snipsnap.render.macro.Macro.
 *
 * @author Stephan J. Schmidt
 */
public class MacroRepository {
  private static MacroRepository instance;

  private final Map<String, Macro> macros = new ConcurrentHashMap<>();

  private MacroRepository() {
    Service.providers(Macro.class).forEach(this::add);
  }

  public static synchronized MacroRepository getInstance() {
    if (null == instance) {
      instance = new MacroRepository();
    }
    return instance;
  }

  public void add(Macro macro) {
    macros.put(macro.getName(), macro);
  }

  public Macro get(String name) {
    return macros.get(name);
  }

  /** All macros in the order of their names. */
  public List<Macro> getAll() {
    return macros.values().stream().sorted(Comparator.comparing(Macro::getName)).toList();
  }
}
