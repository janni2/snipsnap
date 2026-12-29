package org.snipsnap.snip.storage;

import org.snipsnap.jdbc.Tables;
import org.snipsnap.proposal.Proposal;
import org.snipsnap.proposal.ProposalStorage;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.util.List;

/** Keeps the proposals in a database. */
public class JDBCProposalStorage implements ProposalStorage {
  private final JdbcTemplate template;

  public JDBCProposalStorage(DataSource dataSource) {
    // wikis that were installed before there were proposals
    Tables.createMissing(dataSource, "Proposal");
    template = new JdbcTemplate(dataSource);
  }

  @Override
  public void create(Proposal proposal) {
    template.update("INSERT INTO Proposal (id, page, version, content, reason, login, created) VALUES (?,?,?,?,?,?,?)",
      proposal.id(), proposal.page(), proposal.version(), proposal.content(), proposal.reason(), proposal.login(), proposal.created().toString());
  }

  @Override
  public List<Proposal> loadAll() {
    return template.query("SELECT id, page, version, content, reason, login, created FROM Proposal ORDER BY created, page, id",
      (rs, row) -> new Proposal(rs.getString("id"), rs.getString("page"), rs.getInt("version"), rs.getString("content"),
        rs.getString("reason"), rs.getString("login"), LocalDate.parse(rs.getString("created"))));
  }

  @Override
  public void remove(String id) {
    template.update("DELETE FROM Proposal WHERE id=?", id);
  }
}
