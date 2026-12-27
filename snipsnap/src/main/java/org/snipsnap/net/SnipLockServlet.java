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
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.security.AccessController;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;
import org.snipsnap.api.user.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet to lock and unlock snips
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class SnipLockServlet extends HttpServlet {
  private final static Roles ALLOWED_ROLES = new Roles("Admin:Editor");
  private final SnipSpace space;

  private final AccessController controller;

  public SnipLockServlet(SnipSpace space, AccessController controller) {
    this.space = space;
    this.controller = controller;
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    String name = request.getParameter("name");
    Snip snip = space.load(name);

    User user = Application.get().getUser();
    if (user != null && user.getRoles().containsAny(ALLOWED_ROLES)
        && controller.checkPermission(user, AccessController.EDIT_SNIP, snip)) {
      String role = Roles.EDITOR;
      if(user.getRoles().contains(Roles.ADMIN)) {
        role = Roles.ADMIN;
      }

      if (request.getParameter("unlock") != null) {
        snip.getPermissions().remove(Permissions.EDIT_SNIP, role);
      } else {
        snip.getPermissions().add(Permissions.EDIT_SNIP, role);
      }
      space.store(snip);
    }
    Configuration config = Application.get().getConfiguration();
    response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
  }
}