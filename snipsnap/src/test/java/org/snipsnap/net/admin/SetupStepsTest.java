package org.snipsnap.net.admin;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SetupStepsTest {
  @Test
  void installationAsksForDatabaseOnlyOnce() {
    assertEquals(List.of("database", "administrator", "application", "finish"), SetupSteps.forInstallation(true));
    assertEquals(List.of("administrator", "application", "finish"), SetupSteps.forInstallation(false));
  }

  @Test
  void administratorNeverFinishes() {
    assertFalse(SetupSteps.forAdministrator().contains("finish"));
  }

  @Test
  void nextAndPreviousStayInsideOfTheSteps() {
    List<String> steps = SetupSteps.forInstallation(false);
    assertEquals("application", SetupSteps.next(steps, "administrator"));
    assertEquals("finish", SetupSteps.next(steps, "finish"));
    assertEquals("administrator", SetupSteps.previous(steps, "application"));
    assertEquals("administrator", SetupSteps.previous(steps, "administrator"));
  }

  @Test
  void addedStepsComeBeforeTheLastOne() {
    List<String> steps = SetupSteps.forInstallation(false);
    assertEquals("mail", SetupSteps.add(steps, List.of("mail", "application"), "finish"));
    assertEquals(List.of("administrator", "application", "mail", "finish"), steps);
  }
}
