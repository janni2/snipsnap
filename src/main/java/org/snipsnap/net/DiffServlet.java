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

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.versioning.VersionManager;

import jakarta.servlet.RequestDispatcher;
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
 * @version $Id$
 */
public class DiffServlet extends HttpServlet {

  public void doGet(HttpServletRequest request, HttpServletResponse response)
    throws IOException, ServletException {

    String name = request.getParameter("name");
    if (null == name) {
      Configuration config = org.snipsnap.api.app.Application.get().getConfiguration();
      response.sendRedirect(config.getUrl("/space/"+config.getStartSnip()));
      return;
    }
    String oldString = request.getParameter("oldVersion");
    String newString = request.getParameter("newVersion");
    int oldVersion = Integer.parseInt(oldString);
    int newVersion = Integer.parseInt(newString);

    org.snipsnap.api.snip.SnipSpace space = (org.snipsnap.api.snip.SnipSpace)org.snipsnap.api.container.Components.getComponent(org.snipsnap.api.snip.SnipSpace.class);
    org.snipsnap.api.snip.Snip snip = space.load(name);

    VersionManager versionManager = (VersionManager) Components.getComponent(VersionManager.class);
    List diff = versionManager.diff(snip, oldVersion, newVersion);

    request.setAttribute("oldVersion", new Integer(oldVersion));
    request.setAttribute("newVersion", new Integer(newVersion));
    request.setAttribute("snip", snip);
    request.setAttribute("diff", diff);
    request.setAttribute("URI", request.getRequestURL().toString());

    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/diff.jsp");
    dispatcher.forward(request, response);
  }
}