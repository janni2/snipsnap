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

import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet to remove snips from the database.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class SnipRemoveServlet extends HttpServlet {
  public void doPost(HttpServletRequest request, HttpServletResponse response)
          throws ServletException, IOException {
    Application app = Application.get();
    org.snipsnap.api.user.User user = app.getUser();
    Configuration config = app.getConfiguration();

    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      request = new MultipartWrapper(request, config.getEncoding() != null ? config.getEncoding() : "UTF-8");
    }

    String name = request.getParameter("name");
    // TODO include check for current snip (see Access)
    if (user != null && user.isAdmin()) {
      org.snipsnap.api.snip.SnipSpace space = (SnipSpace) Components.getComponent(SnipSpace.class);
      Snip snip = space.load(name);
      if (snip == null) {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
        return;
      }

      // check for comment and remove from comment list
      if (snip.getCommentedSnip() != null) {
        snip.getCommentedSnip().getComments().getComments().remove(snip);
      }

      space.remove(snip);
      response.sendRedirect(config.getUrl("/space/" + config.getStartSnip()));
      return;
    }
    response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
  }
}
