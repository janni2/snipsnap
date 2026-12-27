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
import org.snipsnap.net.filter.RequestGuard;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.user.User;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.snip.SnipFormatter;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.user.AuthenticationService;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Servlet to store comments.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class CommentStoreServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(CommentStoreServlet.class);
  private final AuthenticationService authentication;
  private final SnipSpace space;

  public CommentStoreServlet(AuthenticationService authentication, SnipSpace space) {
    this.authentication = authentication;
    this.space = space;
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
          throws ServletException, IOException {
    Configuration config = Application.get().getConfiguration();
    // If this is not a multipart/form-data request continue
    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      try {
        request = new MultipartWrapper(request, config.getEncoding() != null ? config.getEncoding() : "UTF-8");
      } catch (IllegalArgumentException e) {
        LOG.warn("multipart/form-data wrapper: {}", e.getMessage());
      }
    }

    String name = request.getParameter("comment");
    String content = request.getParameter("content");
    Snip snip = space.load(name);

    if (request.getParameter("preview") != null) {
      request.setAttribute("snip", snip);
      request.setAttribute("preview", SnipFormatter.wikiToXML(snip, content));
      request.setAttribute("content", content);
      request.setAttribute("comment", name);
      RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/comment.jsp");
      dispatcher.forward(request, response);
      return;
    } else if (request.getParameter("cancel") == null) {

      HttpSession session = request.getSession();
      if (session != null) {
        User user = Application.get().getUser();

        if (snip != null && authentication.isAuthenticated(user)) {
          snip.getComments().postComment(content);
        } else {
          response.sendError(HttpServletResponse.SC_FORBIDDEN);
          return;
        }
      }
    } else if (snip == null) {
      // return to referrer if the snip cannot be found
      response.sendRedirect(RequestGuard.localTarget(request, sanitize(request.getParameter("referer")), config.getSnipUrl(config.getStartSnip())));
      return;
    }

    response.sendRedirect(config.getUrl("/comments/" + SnipLink.encode(name)));
  }

  private String sanitize(String parameter) {
    if(parameter != null) {
      return parameter.split("[\r\n]")[0];
    }
    return parameter;
  }
}
