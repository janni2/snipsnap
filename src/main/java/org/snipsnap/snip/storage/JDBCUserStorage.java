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

import org.snipsnap.user.Roles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

/**
 * Keeps the users in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCUserStorage implements UserStorage {
  private final static String SELECT =
    "SELECT applicationOid, login, passwd, email, status, roles, " +
    "cTime, mTime, lastLogin, lastAccess, lastLogout FROM SnipUser ";

  private final JdbcTemplate template;

  public JDBCUserStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public void storageStore(User user) {
    template.update(
      "UPDATE SnipUser SET passwd=?, email=?, status=?, roles=?, " +
      "cTime=?, mTime=?, lastLogin=?, lastAccess=?, lastLogout=? WHERE login=? AND applicationOid=?",
      user.getPasswd(), user.getEmail(), user.getStatus(), user.getRoles().toString(),
      user.getCTime(), user.getMTime(), user.getLastLogin(), user.getLastAccess(), user.getLastLogout(),
      user.getLogin(), user.getApplication());
  }

  public User storageCreate(String login, String passwd, String email) {
    User user = new User(login, passwd, email);
    Timestamp now = new Timestamp(System.currentTimeMillis());
    user.setCTime(now);
    user.setMTime(now);
    user.setLastLogin(now);
    user.setLastAccess(now);
    user.setLastLogout(now);
    user.setApplication(application());
    template.update(
      "INSERT INTO SnipUser (login, passwd, email, status, roles, " +
      "cTime, mTime, lastLogin, lastAccess, lastLogout, applicationOid) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
      user.getLogin(), user.getPasswd(), user.getEmail(), "", "", now, now, now, now, now, user.getApplication());
    return user;
  }

  public void storageRemove(User user) {
    template.update("DELETE FROM SnipUser WHERE login=? AND applicationOid=?",
                    user.getLogin(), user.getApplication());
  }

  public int storageUserCount() {
    return template.queryForObject("SELECT count(*) FROM SnipUser WHERE applicationOid=?",
                                   Integer.class, application());
  }

  public User storageLoad(String login) {
    List<User> users = template.query(SELECT + "WHERE login=? AND applicationOid=?",
                                      JDBCUserStorage::createUser, login, application());
    return users.isEmpty() ? null : users.get(0);
  }

  public List<User> storageAll() {
    return template.query(SELECT + "WHERE applicationOid=? ORDER BY login",
                          JDBCUserStorage::createUser, application());
  }

  private static String application() {
    return (String) Application.get().getObject(Application.OID);
  }

  private static User createUser(ResultSet rs, int row) throws SQLException {
    User user = new User(rs.getString("login"), "", rs.getString("email"));
    user.setPasswdHash(rs.getString("passwd"));
    user.setApplication(rs.getString("applicationOid"));
    user.setStatus(rs.getString("status"));
    user.setRoles(new Roles(rs.getString("roles")));
    user.setCTime(rs.getTimestamp("cTime"));
    user.setMTime(rs.getTimestamp("mTime"));
    user.setLastLogin(rs.getTimestamp("lastLogin"));
    user.setLastAccess(rs.getTimestamp("lastAccess"));
    user.setLastLogout(rs.getTimestamp("lastLogout"));
    return user;
  }
}
