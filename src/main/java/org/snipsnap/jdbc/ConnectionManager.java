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

import com.zaxxer.hikari.HikariDataSource;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;

import javax.sql.DataSource;

/**
 * Provides the connection pool for the configured database.
 */
public class ConnectionManager {
  private static HikariDataSource dataSource;

  public static synchronized DataSource getDataSource() {
    if (null == dataSource) {
      Configuration config = Application.get().getConfiguration();
      HikariDataSource pool = new HikariDataSource();
      pool.setDriverClassName(config.getJdbcDriver());
      pool.setJdbcUrl(config.getJdbcUrl());
      pool.setUsername(config.getJdbcUser());
      pool.setPassword(config.getJdbcPassword());
      pool.setConnectionTimeout(10 * 1000);
      if (config.getJdbcDriver().startsWith("com.mckoi.")) {
        // too old to check connections by itself
        pool.setConnectionTestQuery("SELECT 1");
      }
      dataSource = pool;
    }
    return dataSource;
  }

  /** Forget the connections, the next one is made with the current configuration. */
  public static synchronized void removeInstance() {
    if (null != dataSource) {
      dataSource.close();
      dataSource = null;
    }
  }
}
