package org.snipsnap.proposal;

import java.time.LocalDate;

/**
 * A page as an AI agent would like to have it. Nothing happens until a person accepts it.
 *
 * @param version of the page the proposal was made for, 0 if it is a new page
 * @param login   the user the agent works for
 */
public record Proposal(String id, String page, int version, String content, String reason, String login, LocalDate created) {
  public boolean isNewPage() {
    return version == 0;
  }
}
