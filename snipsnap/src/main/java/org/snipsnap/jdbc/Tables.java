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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Creates the tables of a new installation.
 */
public class Tables {
  private static final Logger LOG = LoggerFactory.getLogger(Tables.class);

  private final static String[][] TABLES = {
    {"Application",
      "applicationOid VARCHAR(100) NOT NULL, name VARCHAR(100) NOT NULL, prefix VARCHAR(100)"},
    {"Snip",
      "name VARCHAR(100) NOT NULL, applicationOid VARCHAR(100) NOT NULL, content TEXT, " +
      "cTime TIMESTAMP NULL, mTime TIMESTAMP NULL, " +
      "cUser VARCHAR(55), mUser VARCHAR(55), oUser VARCHAR(55), " +
      "parentSnip VARCHAR(100), commentSnip VARCHAR(100), " +
      "backLinks TEXT, snipLinks TEXT, labels TEXT, attachments TEXT, " +
      "viewCount INTEGER, permissions VARCHAR(200), version INTEGER"},
    {"SnipVersion",
      "version INTEGER, name VARCHAR(100) NOT NULL, applicationOid VARCHAR(100) NOT NULL, " +
      "content TEXT, mTime TIMESTAMP NULL, mUser VARCHAR(55), labels TEXT, viewCount INTEGER"},
    {"SnipUser",
      "login VARCHAR(100) NOT NULL, applicationOid VARCHAR(100) NOT NULL, " +
      "cTime TIMESTAMP NULL, mTime TIMESTAMP NULL, " +
      "lastLogin TIMESTAMP NULL, lastAccess TIMESTAMP NULL, lastLogout TIMESTAMP NULL, " +
      "passwd VARCHAR(100), email VARCHAR(100), status VARCHAR(50), roles VARCHAR(200)"}
  };

  /** Creates empty tables, existing ones are dropped. */
  public static void create(DataSource dataSource) {
    JdbcTemplate template = new JdbcTemplate(dataSource);
    for (String[] table : TABLES) {
      try {
        template.execute("DROP TABLE " + table[0]);
      } catch (DataAccessException e) {
        LOG.debug("table {} is not dropped, this seems to be a new installation", table[0]);
      }
      template.execute("CREATE TABLE " + table[0] + " (" + table[1] + ")");
    }
  }
}
