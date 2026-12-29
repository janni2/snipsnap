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
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.versioning.ChangeInfo;
import org.snipsnap.versioning.LineDiff;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.versioning.VersionManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Show the differences between two versions of a snip
 *
 * @author Matthias L. Jugel
 */
public class DiffServlet extends HttpServlet {
  private final SnipSpace space;
  private final VersionManager versionManager;
  private final Configuration config;
  private final Pages pages;

  public DiffServlet(SnipSpace space, VersionManager versionManager, Configuration config, Pages pages) {
    this.pages = pages;
    this.config = config;
    this.space = space;
    this.versionManager = versionManager;
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
    throws IOException, ServletException {

    String name = request.getParameter("name");
    if (null == name) {
      response.sendRedirect(config.getUrl("/space/"+config.getStartSnip()));
      return;
    }
    int oldVersion;
    int newVersion;
    try {
      oldVersion = Integer.parseInt(request.getParameter("oldVersion"));
      newVersion = Integer.parseInt(request.getParameter("newVersion"));
    } catch (NumberFormatException e) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST, "not a version");
      return;
    }

    Snip snip = space.load(name);
    Snip older = snip == null ? null : versionManager.loadVersion(snip, oldVersion);
    Snip newer = snip == null ? null : versionManager.loadVersion(snip, newVersion);
    if (older == null || newer == null) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }

    List<ChangeInfo> diff = LineDiff.compare(older.getContent(), newer.getContent());

    request.setAttribute("oldVersion", Integer.valueOf(oldVersion));
    request.setAttribute("newVersion", Integer.valueOf(newVersion));
    request.setAttribute("snip", snip);
    request.setAttribute("diff", diff);

    pages.write("diff", request, response);
  }
}