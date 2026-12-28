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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.user.UserManager;
import org.snipsnap.security.AccessKey;
import org.snipsnap.security.ProgramLogin;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Store an iCalendar.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class iCalServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(iCalServlet.class);

  private final static int WD_CREATED = 201;
  private final static int WD_BAD_REQUEST = 400;
  private final static int WD_UNAUTHORIZED = 401;
  private final UserManager users;
  private final SnipSpace space;
  private final ProgramLogin logins;

  public iCalServlet(UserManager users, SnipSpace space, ProgramLogin logins) {
    this.users = users;
    this.space = space;
    this.logins = logins;
  }

  public void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    HttpSession session = request.getSession();

    String method = request.getMethod();
    String pathInfo = request.getPathInfo();

    // make sure the user is authorized
    User user = logins.authenticate(request.getHeader("Authorization"), AccessKey.Purpose.PROGRAM);
    if (user == null) {
      response.setHeader("WWW-Authenticate", "Basic realm=\"SnipSnap\"");
      response.setStatus(WD_UNAUTHORIZED);
      return;
    } else {
      Application.get().setUser(user);
    }


    String name = user.getLogin();
    String file = pathInfo.substring(1);
    try {
      int slashIdx = pathInfo.indexOf('/', 1);
      if (slashIdx > -1) {
        name = pathInfo.substring(1, slashIdx);
        file = pathInfo.substring(slashIdx + 1);
      }
    } catch (Exception e) {
      // ignore and let the if below handle
    }

    LOG.debug("{}({},{})", method, user.getLogin(), file);

    // check that we have a name and a file
    if (!user.getLogin().equals(name) || null == name || null == file) {
      response.setStatus(WD_BAD_REQUEST);
      return;
    }

    if (user.isReadOnly() && !"GET".equals(method)) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
      return;
    }

    // dispatch to methods
    if ("DELETE".equals(method)) {
      delete(name, file);
    } else if ("PUT".equals(method)) {
      put(name, file, request, response);
    } else if ("GET".equals(method)) {
      get(name, file, request, response);
    }


    response.setStatus(WD_CREATED);
  }

  protected void delete(String name, String file) {
    if (space.exists(name)) {
      Snip userSnip = space.load(name);
      for (Snip snip : space.getChildren(userSnip)) {
        if (snip.getName().equals("calendar-" + name + "-" + file)) {
          space.remove(snip);
        }
      }
    }
  }

  protected void put(String name, String file,
                     HttpServletRequest request, HttpServletResponse response) throws IOException {
    if (space.exists(name)) {
      Snip userSnip = space.load(name);

      StringWriter content = new StringWriter();
      request.getReader().transferTo(content);
      Snip snip = space.create("calendar-" + name + "-" + file, content.toString());
      snip.setParentName(userSnip.getName());
      space.systemStore(snip);
    }
  }

  protected void get(String name, String file,
                     HttpServletRequest request, HttpServletResponse response) throws IOException {
    if (space.exists(name)) {
      PrintWriter w = response.getWriter();
      Snip userSnip = space.load(name);
      for (Snip snip : space.getChildren(userSnip)) {
        if (snip.getName().equals("calendar-" + name + "-" + file)) {
          String content = snip.getContent();
          response.setContentLength(content.length());
          response.setContentType("application/octet-stream");
          w.print(content);
          w.flush();
          w.close();
          return;
        }
      }
    }
  }


}
