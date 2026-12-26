package org.snipsnap.util.log;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import junit.framework.TestCase;
import org.radeox.util.logging.LogHandler;
import org.radeox.util.logging.SystemErrLogger;
import org.slf4j.LoggerFactory;

public class RadeoxLogHandlerTest extends TestCase {
  private final Logger logger = (Logger) LoggerFactory.getLogger("org.radeox");
  private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

  protected void setUp() {
    appender.start();
    logger.addAppender(appender);
    org.radeox.util.logging.Logger.setHandler(new RadeoxLogHandler());
  }

  protected void tearDown() {
    LogHandler original = new SystemErrLogger();
    org.radeox.util.logging.Logger.setHandler(original);
    logger.detachAppender(appender);
  }

  public void testWarning() {
    Exception cause = new Exception("reason");
    org.radeox.util.logging.Logger.warn("a - b {}", cause);
    ILoggingEvent event = appender.list.get(0);
    assertEquals(Level.WARN, event.getLevel());
    assertTrue(event.getFormattedMessage(), event.getFormattedMessage().startsWith("a - b {}"));
    assertEquals("reason", event.getThrowableProxy().getMessage());
  }

  public void testDebugIsQuiet() {
    logger.setLevel(Level.INFO);
    org.radeox.util.logging.Logger.debug("detail");
    assertTrue(appender.list.isEmpty());
    logger.setLevel(null);
  }
}
