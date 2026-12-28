package org.snipsnap.security;

import java.time.LocalDate;

/**
 * Lets a single program log in as a user without knowing their password.
 *
 * @param hash     of the secret part, the key itself is only shown once
 * @param purpose  what the key is good for
 * @param write    whether the program may also change something
 * @param expires  last day the key is good for, null if there is none
 * @param lastUsed null if nobody has used it yet
 */
public record AccessKey(String id, String login, String name, String hash, Purpose purpose, boolean write,
                        LocalDate created, LocalDate expires, LocalDate lastUsed) {
  public enum Purpose {
    /** AI agents at /mcp */
    AGENT,
    /** feed readers, calendars and weblog clients */
    PROGRAM
  }

  public boolean isExpired(LocalDate today) {
    return expires != null && today.isAfter(expires);
  }
}
