package org.snipsnap.date;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class Times {
  /** Files and databases keep milliseconds, a time must not change when it is stored and loaded again. */
  public static Instant now() {
    return Instant.now().truncatedTo(ChronoUnit.MILLIS);
  }
}
