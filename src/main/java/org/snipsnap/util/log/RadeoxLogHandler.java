package org.snipsnap.util.log;

import org.radeox.util.logging.LogHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Passes on what Radeox logs. It only hands over a finished line: "03:14:15.926 WARN   - message" */
public class RadeoxLogHandler implements LogHandler {
  private static final Logger LOG = LoggerFactory.getLogger("org.radeox");

  public void log(String line) {
    log(line, null);
  }

  public void log(String line, Throwable cause) {
    String[] parts = line.split(" - ", 2);
    String level = parts[0].trim();
    String message = parts[parts.length - 1];
    if (level.endsWith("FATAL")) {
      LOG.error(message, cause);
    } else if (level.endsWith("WARN")) {
      LOG.warn(message, cause);
    } else {
      LOG.debug(message, cause);
    }
  }
}
