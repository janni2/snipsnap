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
import org.snipsnap.api.snip.SnipSpaceFactory;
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

  public void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {

    User user = org.snipsnap.api.app.Application.get().getUser();
    AuthenticationService service = (AuthenticationService) org.snipsnap.api.container.Components.getComponent(AuthenticationService.class);

    if (service.isAuthenticated(user)) {
      user.lastAccess();
    }

    String name = request.getPathInfo();
    if (null == name || "/".equals(name)) {
      name = org.snipsnap.api.app.Application.get().getConfiguration().getStartSnip();
    } else {
      name = name.substring(1);
    }

    org.snipsnap.api.config.Configuration config = Application.get().getConfiguration();
    String encodedSpace = config.getEncodedSpace();
    if (encodedSpace != null && encodedSpace.length() > 0) {
      name = name.replace(encodedSpace.charAt(0), ' ');
    }
    org.snipsnap.api.snip.Snip snip = SnipSpaceFactory.getInstance().load(name);

    response.setContentType("text/plain; charset="+Application.get().getConfiguration().getEncoding());
    PrintWriter out = response.getWriter();
    // Snip does not exist
    if (null != snip) {
      snip.handle(request);
      out.println(snip.getContent());
    } else {
      out.println("Snip not found.");
    }
  }
}