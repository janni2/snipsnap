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

package org.snipsnap.jdbc;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import javax.sql.DataSource;

/**
 * Creates the tables of a new installation.
 */
public class Tables {
  private final static String[][] TABLES = {
    {"Snip",
      "name VARCHAR(100) NOT NULL, content TEXT, " +
      "cTime TIMESTAMP NULL, mTime TIMESTAMP NULL, " +
      "cUser VARCHAR(55), mUser VARCHAR(55), oUser VARCHAR(55), " +
      "parentSnip VARCHAR(100), commentSnip VARCHAR(100), " +
      "backLinks TEXT, snipLinks TEXT, labels TEXT, attachments TEXT, " +
      "viewCount INTEGER, permissions VARCHAR(200), version INTEGER"},
    {"SnipVersion",
      "version INTEGER, name VARCHAR(100) NOT NULL, " +
      "content TEXT, mTime TIMESTAMP NULL, mUser VARCHAR(55), labels TEXT, viewCount INTEGER"},
    {"SnipUser",
      "login VARCHAR(100) NOT NULL, " +
      "cTime TIMESTAMP NULL, mTime TIMESTAMP NULL, " +
      "lastLogin TIMESTAMP NULL, lastAccess TIMESTAMP NULL, lastLogout TIMESTAMP NULL, " +
      "passwd VARCHAR(100), email VARCHAR(100), status VARCHAR(50), roles VARCHAR(200)"},
    {"AccessKey",
      "id VARCHAR(16) NOT NULL PRIMARY KEY, login VARCHAR(100) NOT NULL, name VARCHAR(100), hash VARCHAR(64) NOT NULL, " +
      "purpose VARCHAR(20), mayWrite INTEGER, created VARCHAR(10), expires VARCHAR(10), lastUsed VARCHAR(10)"},
    {"Proposal",
      "id VARCHAR(16) NOT NULL PRIMARY KEY, page VARCHAR(100) NOT NULL, version INTEGER, content TEXT, reason TEXT, " +
      "login VARCHAR(100) NOT NULL, created VARCHAR(10)"}
  };

  /** Creates empty tables, existing ones are dropped. */
  public static void create(DataSource dataSource) {
    JdbcTemplate template = new JdbcTemplate(dataSource);
    boolean mysql = isMySql(template);
    template.execute("DROP TABLE IF EXISTS Application");
    for (String[] table : TABLES) {
      template.execute("DROP TABLE IF EXISTS " + table[0]);
      String create = "CREATE TABLE " + table[0] + " (" + table[1] + ")";
      template.execute(mysql ? forMySql(create) : create);
    }
  }

  /** Creates a table that did not exist in earlier versions. */
  public static void createMissing(DataSource dataSource, String name) {
    JdbcTemplate template = new JdbcTemplate(dataSource);
    for (String[] table : TABLES) {
      if (table[0].equals(name)) {
        String create = "CREATE TABLE IF NOT EXISTS " + name + " (" + table[1] + ")";
        template.execute(isMySql(template) ? forMySql(create) : create);
      }
    }
  }

  private static boolean isMySql(JdbcTemplate template) {
    String product = template.execute((ConnectionCallback<String>) connection -> connection.getMetaData().getDatabaseProductName());
    return "MySQL".equals(product) || "MariaDB".equals(product);
  }

  /** Whether the tables are those of a version that kept several wikis in them. */
  public static boolean areOld(DataSource dataSource) {
    return Boolean.TRUE.equals(new JdbcTemplate(dataSource).query("SELECT * FROM Snip WHERE 1=0", (ResultSet snips) -> {
      ResultSetMetaData columns = snips.getMetaData();
      for (int i = 1; i <= columns.getColumnCount(); i++) {
        if ("applicationOid".equalsIgnoreCase(columns.getColumnName(i))) {
          return true;
        }
      }
      return false;
    }));
  }

  /**
   * TEXT ends after 64 KB in MySQL, TIMESTAMP knows no milliseconds and ends in 2038. Without a binary collation
   * "Zwolf" and "Zw\u00f6lf" would be the same name.
   */
  private static String forMySql(String create) {
    return create.replace(" TEXT", " MEDIUMTEXT").replace(" TIMESTAMP", " DATETIME(3)") +
      " CHARACTER SET utf8mb4 COLLATE utf8mb4_bin";
  }
}
