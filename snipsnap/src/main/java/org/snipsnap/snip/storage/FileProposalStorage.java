package org.snipsnap.snip.storage;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.proposal.Proposal;
import org.snipsnap.proposal.ProposalStorage;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/** Keeps each proposal in a file of its own. */
public class FileProposalStorage implements ProposalStorage {
  private final PropertiesDirectory files;

  public FileProposalStorage(Configuration config) {
    files = new PropertiesDirectory(config, "proposals");
  }

  @Override
  public void create(Proposal proposal) {
    Properties values = new Properties();
    values.setProperty("page", proposal.page());
    values.setProperty("version", String.valueOf(proposal.version()));
    values.setProperty("content", proposal.content());
    values.setProperty("reason", proposal.reason());
    values.setProperty("login", proposal.login());
    values.setProperty("created", proposal.created().toString());
    files.store(proposal.id(), values);
  }

  @Override
  public List<Proposal> loadAll() {
    return files.ids().stream().map(this::load).filter(Objects::nonNull)
      .sorted(Comparator.comparing(Proposal::created).thenComparing(Proposal::page).thenComparing(Proposal::id)).toList();
  }

  private Proposal load(String id) {
    Properties values = files.load(id);
    return values == null ? null : new Proposal(id, values.getProperty("page"), Integer.parseInt(values.getProperty("version")),
      values.getProperty("content"), values.getProperty("reason"), values.getProperty("login"), LocalDate.parse(values.getProperty("created")));
  }

  @Override
  public void remove(String id) {
    files.remove(id);
  }
}
