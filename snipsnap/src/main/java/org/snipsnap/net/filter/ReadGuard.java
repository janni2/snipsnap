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
package org.snipsnap.net.filter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.springframework.beans.factory.ObjectProvider;
import org.snipsnap.api.user.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;

/**
 * Shows the content only to users who are logged in, if app.perm.read is not "allow".
 * Everything is refused except for what is necessary to log in, so a new servlet
 * does not reveal anything by accident.
 */
public class ReadGuard {
  /** XML-RPC never gets here. Like the calendars it asks for a password itself. */
  private static final Set<String> OPEN_PATHS = Set.of(
    "/exec/login.jsp", "/exec/authenticate",
    "/exec/register.jsp", "/exec/newuser",
    "/exec/forgot.jsp", "/exec/mailkey", "/exec/changepass.jsp", "/exec/changepass",
    "/admin/configure", "/admin/themeimage",
    "/favicon.ico", "/robots.txt");
  private static final String[] OPEN_DIRECTORIES = {"/theme/", "/admin/css/", "/admin/images/", "/exec/ical/"};
  private static final String FEED = "/exec/rss";

  private ReadGuard() {
  }

  /** Search engines are users without being guests, but nobody checked who they are. */
  public static boolean mayRead(Configuration config, User user) {
    return !config.deny(Configuration.APP_PERM_READ)
      || user != null && !user.isGuest() && !user.isNonUser();
  }

  static boolean isOpen(String path) {
    if (OPEN_PATHS.contains(path)) {
      return true;
    }
    for (String directory : OPEN_DIRECTORIES) {
      if (path.startsWith(directory)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Answers the request with the login page if the user may not read.
   *
   * @param path   decoded path inside of the application
   * @param target the same path as it was requested, to return to after the login
   * @return true if the request is allowed
   */
  static boolean check(HttpServletRequest request, HttpServletResponse response, String path, String target,
                       ObjectProvider<AuthenticationService> authentication)
    throws IOException, ServletException {
    Application app = Application.get();
    Configuration config = app.getConfiguration();
    // choosing a theme changes the session and is no part of the login
    if (mayRead(config, app.getUser()) || isOpen(path) && request.getParameter("theme") == null) {
      return true;
    }

    if (FEED.equals(path)) {
      // feed readers cannot fill in the login page
      User user = authenticate(request.getHeader("Authorization"), authentication);
      if (user != null) {
        app.setUser(user);
        return true;
      }
      response.setHeader("WWW-Authenticate", "Basic realm=\"SnipSnap\", charset=\"UTF-8\"");
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
      return false;
    }

    if ("GET".equals(request.getMethod())) {
      String query = request.getQueryString();
      request.setAttribute("referer", config.getUrl(target + (query == null ? "" : "?" + query)));
    }
    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    request.getRequestDispatcher("/exec/login.jsp").forward(request, response);
    return false;
  }

  private static User authenticate(String header, ObjectProvider<AuthenticationService> authentication) {
    if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
      return null;
    }
    String[] credentials;
    try {
      byte[] decoded = Base64.getDecoder().decode(header.substring(6).trim());
      credentials = new String(decoded, StandardCharsets.UTF_8).split(":", 2);
    } catch (IllegalArgumentException e) {
      return null;
    }
    if (credentials.length < 2) {
      return null;
    }
    return authentication.getObject().authenticate(credentials[0], credentials[1]);
  }
}
