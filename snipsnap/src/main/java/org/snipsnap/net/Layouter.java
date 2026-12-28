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

import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;

import java.io.IOException;
import java.util.Set;

/**
 * Shows the page a servlet has forwarded to, and those that need no preparation.
 *
 * @author Matthias L. Jugel
 */
public class Layouter extends HttpServlet {
  private static final Set<String> PAGES = Set.of("login", "forgot", "changepass", "register", "post");

  private final Pages pages;

  public Layouter(Pages pages) {
    this.pages = pages;
  }

  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
    String path = request.getPathInfo();
    if (path == null || "/".equals(path)) {
      Configuration config = Application.get().getConfiguration();
      response.sendRedirect(config.getUrl("/space/" + config.getStartSnip()));
      return;
    }
    String page = path.substring(1).replaceFirst("\\.jsp$", "");
    boolean prepared = request.getDispatcherType() == DispatcherType.FORWARD;
    if (!prepared && !PAGES.contains(page) || !pages.write(page, request, response)) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    doGet(request, response);
  }
}
