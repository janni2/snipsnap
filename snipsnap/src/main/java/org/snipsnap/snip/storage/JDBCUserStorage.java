/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */

package org.snipsnap.snip.storage;

import org.snipsnap.date.Times;
import org.snipsnap.jdbc.SqlTimes;
import org.snipsnap.user.Roles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * Keeps the users in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCUserStorage implements UserStorage {
  private final static String SELECT =
    "SELECT login, passwd, email, status, roles, " +
    "cTime, mTime, lastLogin, lastAccess, lastLogout FROM SnipUser ";

  private final JdbcTemplate template;

  public JDBCUserStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public void storageStore(User user) {
    template.update(
      "UPDATE SnipUser SET passwd=?, email=?, status=?, roles=?, " +
      "cTime=?, mTime=?, lastLogin=?, lastAccess=?, lastLogout=? WHERE login=?",
      user.getPasswd(), user.getEmail(), user.getStatus(), user.getRoles().toString(),
      SqlTimes.of(user.getCTime()), SqlTimes.of(user.getMTime()), SqlTimes.of(user.getLastLogin()),
      SqlTimes.of(user.getLastAccess()), SqlTimes.of(user.getLastLogout()),
      user.getLogin());
  }

  public User storageCreate(String login, String passwd, String email) {
    User user = new User(login, passwd, email);
    Instant now = Times.now();
    user.setCTime(now);
    user.setMTime(now);
    user.setLastLogin(now);
    user.setLastAccess(now);
    user.setLastLogout(now);
    Timestamp sqlNow = SqlTimes.of(now);
    template.update(
      "INSERT INTO SnipUser (login, passwd, email, status, roles, " +
      "cTime, mTime, lastLogin, lastAccess, lastLogout) VALUES (?,?,?,?,?,?,?,?,?,?)",
      user.getLogin(), user.getPasswd(), user.getEmail(), "", "", sqlNow, sqlNow, sqlNow, sqlNow, sqlNow);
    return user;
  }

  public void storageRemove(User user) {
    template.update("DELETE FROM SnipUser WHERE login=?", user.getLogin());
  }

  public int storageUserCount() {
    return template.queryForObject("SELECT count(*) FROM SnipUser", Integer.class);
  }

  public User storageLoad(String login) {
    List<User> users = template.query(SELECT + "WHERE login=?",
                                      JDBCUserStorage::createUser, login);
    return users.isEmpty() ? null : users.get(0);
  }

  public List<User> storageAll() {
    return template.query(SELECT + "ORDER BY login", JDBCUserStorage::createUser);
  }

  private static User createUser(ResultSet rs, int row) throws SQLException {
    User user = new User(rs.getString("login"), "", rs.getString("email"));
    user.setPasswdHash(rs.getString("passwd"));
    user.setStatus(rs.getString("status"));
    user.setRoles(new Roles(rs.getString("roles")));
    user.setCTime(SqlTimes.get(rs, "cTime"));
    user.setMTime(SqlTimes.get(rs, "mTime"));
    user.setLastLogin(SqlTimes.get(rs, "lastLogin"));
    user.setLastAccess(SqlTimes.get(rs, "lastAccess"));
    user.setLastLogout(SqlTimes.get(rs, "lastLogout"));
    return user;
  }
}
