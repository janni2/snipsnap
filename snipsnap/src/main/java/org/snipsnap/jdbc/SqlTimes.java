package org.snipsnap.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

/** Not every database driver knows Instant, so only here times are the ones of JDBC. */
public class SqlTimes {
  public static Timestamp of(Instant time) {
    return time == null ? null : Timestamp.from(time);
  }

  public static Instant get(ResultSet row, String column) throws SQLException {
    Timestamp time = row.getTimestamp(column);
    return time == null ? null : time.toInstant();
  }
}
