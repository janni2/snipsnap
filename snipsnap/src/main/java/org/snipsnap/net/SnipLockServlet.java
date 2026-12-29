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
import org.snipsnap.security.Permission;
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
  private final Configuration config;


  public SnipLockServlet(SnipSpace space, Configuration config) {
    this.config = config;
    this.space = space;
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    String name = request.getParameter("name");
    Snip snip = space.load(name);

    User user = Application.get().getUser();
    if (user != null && user.getRoles().containsAny(ALLOWED_ROLES)
        && Permission.EDIT_SNIP.isAllowed(user, snip)) {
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
    response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
  }
}