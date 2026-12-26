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
package org.snipsnap.net;

import java.util.Map;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.util.ApplicationAwareMap;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.sql.Timestamp;
import java.util.HashMap;

/**
 * Handler for CSS Stylesheets (virtual)
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class CssHandlerServlet extends HttpServlet {
  private final static String THEME_NAME = "snipsnap.theme.name";

  ApplicationAwareMap<Map<String, Snip>> styleSheets = new ApplicationAwareMap<>(HashMap::new);
  ApplicationAwareMap<Map<String, Timestamp>> timeStamps = new ApplicationAwareMap<>(HashMap::new);

  private String getStyleSheet(HttpServletRequest request) {
    String theme = getTheme(request);
    String id = request.getPathInfo();
    String themeId = theme + id;
    // get cssSnip for the theme id
    Snip cssSnip = styleSheets.get().get(themeId);
    Timestamp cssTimestamp = timeStamps.get().get(themeId);
    if (null == cssSnip || null == cssTimestamp || cssSnip.getMTime().after(cssTimestamp)) {
      SnipSpace space = Components.getComponent(SnipSpace.class);
      String snipName = org.snipsnap.api.config.Configuration.SNIPSNAP_THEMES + "/" + theme + ("/default.css".equals(id) ? "/css" : id);
      cssSnip = space.load(snipName);
      styleSheets.get().put(themeId, cssSnip);
      timeStamps.get().put(themeId, (Timestamp) cssSnip.getMTime().clone());
    }

    return cssSnip.getContent();
  }

  protected long getLastModified(HttpServletRequest request) {
    Timestamp ts = timeStamps.get().get(getTheme(request) + request.getPathInfo());
    return (ts != null ? ts.getTime() / 1000 * 1000 : super.getLastModified(request));
  }

  private String getTheme(HttpServletRequest request) {
    HttpSession session = request.getSession();
    String sessionTheme = (String) session.getAttribute(THEME_NAME);
    Configuration config = Application.get().getConfiguration();
    return sessionTheme == null ? config.getTheme() : sessionTheme;
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws ServletException, IOException {
    if (request.getParameter("theme") != null) {
      HttpSession session = request.getSession();
      session.setAttribute(THEME_NAME, request.getParameter("theme"));
      timeStamps.get().clear();
      String referer = request.getHeader("REFERER");
      if (referer == null || referer.length() == 0) {
        Configuration config = Application.get().getConfiguration();
        referer = config.getSnipUrl(config.getStartSnip());
      }
      response.sendRedirect(referer);
      return;
    }
    try {
      String content = getStyleSheet(request);
      response.setContentType("text/css");
      response.setContentLength(content.length());
      BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(response.getOutputStream()));
      writer.write(content);
      writer.flush();
    } catch (Exception e) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }
  }
}
