/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002,2003 Fraunhofer Gesellschaft
 * Fraunhofer Institut for Computer Architecture and Software Technology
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
package org.snipsnap.net.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.XMLSnipExport;
import org.snipsnap.snip.XMLSnipImport;
import org.snipsnap.snip.storage.SnipSerializer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.beans.factory.ObjectProvider;

public class SetupTheme implements SetupHandler {
  private static final Logger LOG = LoggerFactory.getLogger(SetupTheme.class);
  private final ObjectProvider<SnipSpace> space;
  private final ObjectProvider<XMLSnipImport> snipImport;
  private final ObjectProvider<XMLSnipExport> snipExport;

  public SetupTheme(ObjectProvider<SnipSpace> space, ObjectProvider<XMLSnipImport> snipImport,
                    ObjectProvider<XMLSnipExport> snipExport) {
    this.space = space;
    this.snipImport = snipImport;
    this.snipExport = snipExport;
  }

  public String getName() {
    return "theme";
  }

  @Override
  public Map<String, Object> getValues(HttpServletRequest request, Configuration config) {
    Map<String, Object> themes = new TreeMap<>(ThemeHelper.getThemeDocuments(config, ThemeHelper.CONTENT));
    Map<String, Object> installed = config.isConfigured() ? ThemeHelper.getInstalledThemes(space.getObject()) : Map.of();
    installed.forEach((name, snip) -> themes.put(name, ((Snip) snip).getContent()));
    return Map.of("themes", themes, "installed", installed.keySet());
  }

  List<String> ignoreElements = Arrays.asList(new String[]{
    SnipSerializer.SNIP_BACKLINKS,
    SnipSerializer.SNIP_CUSER,
    SnipSerializer.SNIP_MUSER,
    SnipSerializer.SNIP_OUSER,
    SnipSerializer.SNIP_PARENT,
    SnipSerializer.SNIP_COMMENTED,
    SnipSerializer.SNIP_SNIPLINKS,
    SnipSerializer.SNIP_VERSION,
    SnipSerializer.SNIP_VIEWCOUNT
  });

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    String themeName = request.getParameter(Configuration.APP_THEME);
    if (null == themeName) {
      return errors;
    }

    if (config.isConfigured()) {
      SnipSpace space = this.space.getObject();
      boolean installed = ThemeHelper.getInstalledThemes(space).containsKey(themeName);
      if (request.getParameter("export") != null && installed) {
        List<Snip> snips = Arrays.asList(space.match("SnipSnap/themes/" + themeName));

        response.setContentType("text/xml");
        try {
          snipExport.getObject().store(response.getOutputStream(), snips, null, null, ignoreElements, config.getFilePath());
          return null;
        } catch (IOException e) {
          errors.put("config.theme.export", "config.theme.export");
          return errors;
        }
      } else if (!installed) {
        try {
          File themeFile = (File) ThemeHelper.getThemeDocuments(config, ThemeHelper.FILES).get(themeName);
          snipImport.getObject().load(new FileInputStream(themeFile), XMLSnipImport.OVERWRITE | XMLSnipImport.IMPORT_SNIPS);
        } catch (IOException e) {
          errors.put(Configuration.APP_THEME, Configuration.APP_THEME);
          LOG.error("unable to load the theme", e);
          return errors;
        }
      }
    }

    config.setTheme(themeName);
    return errors;
  }

}
