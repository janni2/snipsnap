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

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.components.SearchService;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.mcp.McpServer;
import org.snipsnap.mcp.WikiTools;
import org.snipsnap.net.filter.ReadGuard;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.BasicLogin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Lets AI agents search and read the pages that their user may read, see {@link McpServer}. */
public class McpServlet extends HttpServlet {
  private static final int MAX_LENGTH = 100_000;

  private final AuthenticationService authentication;
  private final McpServer server;

  public McpServlet(AuthenticationService authentication, SearchService search, SnipSpace space) {
    this.authentication = authentication;
    server = new McpServer(new WikiTools(search, space), ConfigurationProxy.getInstance().getVersion());
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    // agents are no browsers: a web site must not read an internal wiki through the browser of a visitor
    if (request.getHeader("Origin") != null) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
      return;
    }
    if (!isAllowed(request.getHeader("Authorization"))) {
      response.setHeader("WWW-Authenticate", "Basic realm=\"SnipSnap\", charset=\"UTF-8\"");
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
      return;
    }
    String type = request.getContentType();
    if (type == null || !type.split(";")[0].trim().equalsIgnoreCase("application/json")) {
      response.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
      return;
    }
    byte[] message = request.getInputStream().readNBytes(MAX_LENGTH + 1);
    if (message.length > MAX_LENGTH) {
      response.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
      return;
    }

    McpServer.Answer answer = server.answer(message, request::getHeader);
    response.setStatus(answer.status());
    response.setHeader("Cache-Control", "no-store");
    if (answer.body() != null) {
      byte[] body = answer.body().getBytes(StandardCharsets.UTF_8);
      response.setContentType("application/json");
      response.setContentLength(body.length);
      response.getOutputStream().write(body);
    }
  }

  /** A wrong password is always refused, so that nobody wonders why pages are missing. */
  private boolean isAllowed(String authorization) {
    Application app = Application.get();
    Configuration config = app.getConfiguration();
    if (authorization == null) {
      return ReadGuard.mayRead(config, null) && !"Basic".equals(config.getAuth());
    }
    BasicLogin login = BasicLogin.of(authorization);
    User user = login == null ? null : authentication.authenticate(login.login(), login.password());
    if (user == null) {
      return false;
    }
    app.setUser(user);
    return ReadGuard.mayRead(config, user);
  }
}
