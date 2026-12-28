package org.snipsnap.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Everybody who is not logged in: guests and the robots of search engines, which a page of the configuration lists. */
public class Visitors {
  private static final Logger LOG = LoggerFactory.getLogger(Visitors.class);

  /** A part of the user agent and the address of the robot. */
  private final Map<String, String> robots = new LinkedHashMap<>();

  public Visitors(SnipSpace space) {
    Snip list = space.load(Configuration.SNIPSNAP_CONFIG_ROBOTS);
    if (list != null) {
      list.getContent().lines().filter(line -> !line.isEmpty() && !line.startsWith("#")).forEach(line -> {
        int end = line.indexOf(' ');
        if (end < 0) {
          LOG.warn("{}: no address in '{}'", Configuration.SNIPSNAP_CONFIG_ROBOTS, line);
        } else {
          robots.put(line.substring(0, end), line.contains("IGNORE") ? "IGNORE" : line.substring(end + 1));
        }
      });
    }
  }

  public User get(HttpServletRequest request) {
    String agent = request.getHeader("User-Agent");
    if (agent != null) {
      String name = agent.toLowerCase(Locale.ROOT);
      for (Map.Entry<String, String> robot : robots.entrySet()) {
        if (name.contains(robot.getKey().toLowerCase(Locale.ROOT))) {
          User user = visitor(robot.getKey(), robot.getValue());
          user.setNonUser(true);
          return user;
        }
      }
    }
    User guest = visitor("Guest", "");
    guest.setGuest(true);
    return guest;
  }

  /** Has no password, so nobody has to wait until one is hashed. */
  private static User visitor(String name, String address) {
    return new User(name, "", address);
  }
}
