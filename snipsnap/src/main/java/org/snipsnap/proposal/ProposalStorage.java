package org.snipsnap.proposal;

import java.util.List;

public interface ProposalStorage {
  void create(Proposal proposal);

  /** The oldest first. */
  List<Proposal> loadAll();

  void remove(String id);
}
