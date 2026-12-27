package org.snipsnap.net.admin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** The pages of the setup and their order. The names are those of the handlers and JSP pages. */
final class SetupSteps {
  static final List<String> LOGIN = List.of("login");

  private static final String FINISH = "finish";
  private static final List<String> EXPERT =
    List.of("theme", "localization", "permissions", "mail", "moblog", "proxy", "expert");
  private static final List<String> MANAGE =
    List.of("users", "import", "export", "search", "maintenance");

  private SetupSteps() {
  }

  static List<String> forInstallation(boolean withDatabase) {
    List<String> steps = new ArrayList<>();
    if (withDatabase) {
      steps.add("database");
    }
    steps.addAll(List.of("administrator", "application", FINISH));
    return steps;
  }

  static List<String> forAdministrator() {
    List<String> steps = new ArrayList<>();
    steps.add("application");
    steps.addAll(EXPERT);
    steps.addAll(MANAGE);
    return steps;
  }

  /**
   * Add steps in front of the last one.
   *
   * @return the step to go on with, the first new one if the current step was the last one
   */
  static String add(List<String> steps, Collection<String> more, String current) {
    int index = Math.max(0, steps.indexOf(current));
    steps.remove(FINISH);
    for (String step : more) {
      if (!steps.contains(step)) {
        steps.add(step);
      }
    }
    steps.add(FINISH);
    return steps.get(index);
  }

  static String addExpert(List<String> steps, String current) {
    return add(steps, EXPERT, current);
  }

  static String next(List<String> steps, String current) {
    return steps.get(Math.min(steps.indexOf(current) + 1, steps.size() - 1));
  }

  static String previous(List<String> steps, String current) {
    return steps.get(Math.max(steps.indexOf(current) - 1, 0));
  }
}
