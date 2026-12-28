package org.snipsnap.snip.storage;

import org.snipsnap.jdbc.Tables;
import org.snipsnap.security.AccessKey;
import org.snipsnap.security.AccessKeyStorage;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Keeps the access keys in a database. */
public class JDBCAccessKeyStorage implements AccessKeyStorage {
  private static final String SELECT = "SELECT id, login, name, hash, purpose, mayWrite, created, expires, lastUsed FROM AccessKey ";

  private final JdbcTemplate template;

  public JDBCAccessKeyStorage(DataSource dataSource) {
    // wikis that were installed before there were keys
    Tables.createMissing(dataSource, "AccessKey");
    template = new JdbcTemplate(dataSource);
  }

  @Override
  public void create(AccessKey key) {
    template.update("INSERT INTO AccessKey (id, login, name, hash, purpose, mayWrite, created, expires, lastUsed) VALUES (?,?,?,?,?,?,?,?,?)",
      key.id(), key.login(), key.name(), key.hash(), key.purpose().name(), key.write() ? 1 : 0,
      key.created().toString(), key.expires() == null ? null : key.expires().toString(),
      key.lastUsed() == null ? null : key.lastUsed().toString());
  }

  @Override
  public AccessKey load(String id) {
    return template.query(SELECT + "WHERE id=?", JDBCAccessKeyStorage::createKey, id).stream().findFirst().orElse(null);
  }

  @Override
  public List<AccessKey> loadAll(String login) {
    return template.query(SELECT + "WHERE login=? ORDER BY created, id", JDBCAccessKeyStorage::createKey, login);
  }

  @Override
  public void setLastUsed(String id, LocalDate day) {
    template.update("UPDATE AccessKey SET lastUsed=? WHERE id=?", day.toString(), id);
  }

  @Override
  public void remove(String id) {
    template.update("DELETE FROM AccessKey WHERE id=?", id);
  }

  private static AccessKey createKey(ResultSet rs, int row) throws SQLException {
    return new AccessKey(rs.getString("id"), rs.getString("login"), rs.getString("name"), rs.getString("hash"),
      AccessKey.Purpose.valueOf(rs.getString("purpose")), rs.getInt("mayWrite") != 0,
      LocalDate.parse(rs.getString("created")), parse(rs.getString("expires")), parse(rs.getString("lastUsed")));
  }

  private static LocalDate parse(String day) {
    return day == null ? null : LocalDate.parse(day);
  }
}
