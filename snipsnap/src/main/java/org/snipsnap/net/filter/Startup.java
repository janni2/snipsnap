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
package org.snipsnap.net.filter;

import jakarta.servlet.ServletException;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.Globals;
import org.snipsnap.jdbc.Tables;
import org.snipsnap.jdbc.ConnectionManager;
import org.snipsnap.net.admin.ThemeHelper;
import org.snipsnap.user.Digest;
import org.springframework.beans.factory.ObjectProvider;

/** Loads the configuration of the server and of the wiki before the first request. */
class Startup {
  private static final Logger LOG = LoggerFactory.getLogger(Startup.class);

  private final File home;
  private final String configuredKey;
  private final String port;
  private final ObjectProvider<ConfigurationManager> configurations;
  private final ObjectProvider<SnipSpace> space;

  Startup(File home, String configuredKey, String port, ObjectProvider<ConfigurationManager> configurations,
          ObjectProvider<SnipSpace> space) {
    this.home = home;
    this.configuredKey = configuredKey;
    this.port = port;
    this.configurations = configurations;
    this.space = space;
  }

  void run(Globals globals) throws ServletException {
    home.mkdirs();
    globals.setWebInfDir(home);
    File configFile = new File(home, "application.conf");
    LOG.info("SnipSnap {}", globals.getVersion());
    try (BufferedReader br = new BufferedReader(new InputStreamReader(getClass().getResourceAsStream("/defaults/copyright.txt")))) {
      br.lines().forEach(LOG::info);
    } catch (IOException e) {
      LOG.warn("unable to show the copyright", e);
    }

    if (configFile.exists()) {
      try (FileInputStream in = new FileInputStream(configFile)) {
        globals.loadGlobals(in);
      } catch (IOException e) {
        throw new ServletException("unable to load " + configFile, e);
      }
      if (globals.isInstalled() && !"file".equals(globals.getDatabase())
          && String.valueOf(globals.getJdbcDriver()).startsWith("com.mckoi.")) {
        throw new ServletException(home + " uses the database Mckoi, which is not included anymore. Nothing was changed. "
            + "An old installation cannot be updated, start with an empty directory, see README.md");
      }
      if (globals.isInstalled() && isOld(globals)) {
        throw new ServletException(home + " has the layout of a version that could keep several wikis. Nothing was changed. "
            + "An old installation cannot be updated, start with an empty directory, see README.md");
      }
    } else {
      globals.setGlobal(Globals.APP_PORT, port);
    }

    String installKey = globals.getInstallKey();
    if (null == installKey || "".equals(installKey)) {
      globals.setInstallKey("".equals(configuredKey) ? Digest.createRandomKey() : configuredKey);
      try (FileOutputStream out = new FileOutputStream(configFile)) {
        globals.storeGlobals(out);
      } catch (IOException e) {
        LOG.error("unable to store the installation key", e);
      }
    }

    try {
      ThemeHelper.copyThemes(new File(home, "themes"));
    } catch (IOException e) {
      throw new ServletException("unable to create the themes in " + home, e);
    }

    if (!globals.isInstalled()) {
      LOG.info("Please finish the installation, visit http://localhost:{}/admin/configure?key={}", port, globals.getInstallKey());
    } else {
      loadWiki(globals);
    }
  }

  private void loadWiki(Globals globals) throws ServletException {
    Snip snip = space.getObject().load(Configuration.SNIPSNAP_CONFIG);
    if (null == snip) {
      LOG.warn("the installation is not finished, visit http://localhost:{}/admin/configure?key={}", port, globals.getInstallKey());
      return;
    }
    Configuration config = ConfigurationProxy.newInstance();
    try {
      config.load(new ByteArrayInputStream(snip.getContent().getBytes()));
    } catch (IOException e) {
      throw new ServletException("unable to load " + Configuration.SNIPSNAP_CONFIG, e);
    }
    configurations.getObject().set(config);
    LOG.info("loaded {}: {}", config.getName(), config.getUrl());
  }

  private static boolean isOld(Globals globals) {
    if (!"file".equals(globals.getDatabase())) {
      return Tables.areOld(ConnectionManager.getDataSource());
    }
    File[] wikis = new File(globals.getFileStore()).listFiles(file -> new File(file, "prefix.properties").exists());
    return null != wikis && wikis.length > 0;
  }
}
