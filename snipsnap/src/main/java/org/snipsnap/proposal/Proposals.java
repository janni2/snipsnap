package org.snipsnap.proposal;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.security.Permission;
import org.snipsnap.snip.PageStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** What AI agents have proposed and nobody has decided yet. */
public class Proposals {
  private final ProposalStorage storage;
  private final SnipSpace space;
  /** Every page shows how many there are, so they are only read once. */
  private List<Proposal> open;

  public Proposals(ProposalStorage storage, SnipSpace space) {
    this.storage = storage;
    this.space = space;
  }

  /** The oldest first. */
  public synchronized List<Proposal> getAll() {
    if (open == null) {
      open = List.copyOf(storage.loadAll());
    }
    return open;
  }

  public Optional<Proposal> get(String id) {
    return getAll().stream().filter(proposal -> proposal.id().equals(id)).findFirst();
  }

  /** Takes the place of what the same user has proposed for this page before. */
  public synchronized Proposal propose(String page, String content, String reason, User user) {
    Proposal proposal = new Proposal(UUID.randomUUID().toString().replace("-", "").substring(0, 16), page, version(space.load(page)),
      content, reason, user.getLogin(), LocalDate.now());
    List<Proposal> old = getAll().stream()
      .filter(other -> other.page().equalsIgnoreCase(page) && other.login().equals(user.getLogin())).toList();
    storage.create(proposal);
    old.forEach(other -> storage.remove(other.id()));
    open = null;
    return proposal;
  }

  /** The text the page gets if the user accepts the proposal. Who accepts it has read it, so the page is checked. */
  public static String textOf(Proposal proposal, User user) {
    return PageStatus.mark(PageStatus.createByAgent(proposal.content(), proposal.created(), proposal.login()), false,
      LocalDate.now(), user.getLogin());
  }

  /** False if somebody has changed the page in the meantime, the proposal would undo that. */
  public boolean isCurrent(Proposal proposal) {
    return version(space.load(proposal.page())) == proposal.version();
  }

  public boolean mayDecide(Proposal proposal, User user) {
    Snip snip = space.load(proposal.page());
    return (snip == null ? Permission.CREATE_SNIP : Permission.EDIT_SNIP).isAllowed(user, snip);
  }

  /** @return false if nothing was changed, because the proposal is gone or does not fit to the page anymore */
  public synchronized boolean accept(Proposal proposal, User user) {
    if (!getAll().contains(proposal) || !isCurrent(proposal)) {
      return false;
    }
    String text = textOf(proposal, user);
    Snip snip = space.load(proposal.page());
    if (snip == null) {
      space.create(proposal.page(), text);
    } else {
      snip.setContent(text);
      space.store(snip);
    }
    remove(proposal);
    return true;
  }

  public synchronized void remove(Proposal proposal) {
    storage.remove(proposal.id());
    open = null;
  }

  private static int version(Snip snip) {
    return snip == null ? 0 : Math.max(1, snip.getVersion());
  }
}
