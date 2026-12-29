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

import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.versioning.VersionManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Show a given version of a snip
 *
 * @author Stephan J. Schmidt
 */

public class SnipVersionServlet extends HttpServlet {
  private final SnipSpace space;
  private final VersionManager versionManager;
  private final Configuration config;
  private final Pages pages;

  public SnipVersionServlet(SnipSpace space, VersionManager versionManager, Configuration config, Pages pages) {
    this.pages = pages;
    this.config = config;
    this.space = space;
    this.versionManager = versionManager;
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
    throws IOException, ServletException {

    final String name = request.getParameter("name");
    if (null == name) {
      response.sendRedirect(config.getUrl("/space/"+config.getStartSnip()));
      return;
    }

    int version;
    try {
      version = Integer.parseInt(request.getParameter("version"));
    } catch (NumberFormatException e) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST, "not a version");
      return;
    }

    Snip snip = space.load(name);
    Snip versionSnip = snip == null ? null : versionManager.loadVersion(snip, version);
    if (versionSnip == null) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }

    request.setAttribute("snip", snip);
    request.setAttribute("versionSnip", versionSnip);
    request.setAttribute("version", Integer.valueOf(version));
    request.setAttribute("maxVersion", Integer.valueOf(snip.getVersion()));

    pages.write("versionsnip", request, response);
  }
}