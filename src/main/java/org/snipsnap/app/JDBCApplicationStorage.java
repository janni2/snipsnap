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

package org.snipsnap.app;

import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.storage.ApplicationStorage;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Keeps the applications in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCApplicationStorage implements ApplicationStorage {
  private final JdbcTemplate template;

  public JDBCApplicationStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public Map<String, Properties> getApplications() {
    Map<String, Properties> applications = new HashMap<>();
    template.query("SELECT applicationOid, name, prefix FROM Application", rs -> {
      applications.put(rs.getString(3), properties(rs.getString(1), rs.getString(2), rs.getString(3)));
    });
    return applications;
  }

  public void removeApplication(String oid) {
    template.update("DELETE FROM Application WHERE applicationOid=?", oid);
  }

  public Properties createApplication(String name, String prefix) {
    String oid = UUID.randomUUID().toString();
    template.update("INSERT INTO Application (applicationOid, name, prefix) VALUES (?,?,?)", oid, name, prefix);
    return properties(oid, name, prefix);
  }

  private static Properties properties(String oid, String name, String prefix) {
    Properties properties = new Properties();
    properties.setProperty(OID, oid);
    properties.setProperty(NAME, name);
    properties.setProperty(PREFIX, prefix);
    return properties;
  }
}
