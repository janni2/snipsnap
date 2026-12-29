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
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.ReferrerBlacklist;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.api.user.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Output the raw content of a snip
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class SnipRawServlet extends HttpServlet {
  private final AuthenticationService authentication;
  private final SnipSpace space;
  private final ReferrerBlacklist blacklist;

  public SnipRawServlet(AuthenticationService authentication, SnipSpace space, ReferrerBlacklist blacklist) {
    this.blacklist = blacklist;
    this.authentication = authentication;
    this.space = space;
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {

    User user = Application.get().getUser();

    if (authentication.isAuthenticated(user)) {
      user.lastAccess();
    }

    String name = request.getPathInfo();
    if (null == name || "/".equals(name)) {
      name = Application.get().getConfiguration().getStartSnip();
    } else {
      name = name.substring(1);
    }

    Configuration config = Application.get().getConfiguration();
    String encodedSpace = config.getEncodedSpace();
    if (encodedSpace != null && encodedSpace.length() > 0) {
      name = name.replace(encodedSpace.charAt(0), ' ');
    }
    Snip snip = space.load(name);

    response.setContentType("text/plain; charset=UTF-8");
    PrintWriter out = response.getWriter();
    // Snip does not exist
    if (null != snip) {
      snip.getAccess().handle(snip.getName(), request, blacklist);
      space.delayedStore(snip);
      out.println(snip.getContent());
    } else {
      response.setStatus(HttpServletResponse.SC_NOT_FOUND);
      out.println("Snip not found.");
    }
  }
}