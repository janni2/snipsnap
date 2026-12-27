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
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.security.AccessController;
import org.snipsnap.snip.SnipFormatter;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Servlet to store snips into the database after they have been edited.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class SnipStoreServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(SnipStoreServlet.class);
  private final SnipSpace space;
  private final AuthenticationService authentication;
  private final AccessController accessController;

  public SnipStoreServlet(SnipSpace space, AuthenticationService authentication, AccessController accessController) {
    this.space = space;
    this.authentication = authentication;
    this.accessController = accessController;
  }

  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    response.sendRedirect(Application.get().getConfiguration().getUrl());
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

    String name = request.getParameter("name");
    String parent = request.getParameter("parent");
    String content = request.getParameter("content");

    // cancel pressed, return to snip or referer
    if (request.getParameter("cancel") != null) {
      if (null == name || "".equals(name)) {
        response.sendRedirect(RequestGuard.localTarget(request, sanitize(request.getParameter("referer")), config.getSnipUrl(config.getStartSnip())));
      } else {
        response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
      }
      return;
    }

    // if the name is empty show an error
    if (null == name || "".equals(name)) {
      RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/edit");
      request.setAttribute("error", "snip.name.empty");
      dispatcher.forward(request, response);
      return;
    }

    if (parent != null && !"".equals(parent)) {
      name = parent + "/" + name;
    }

    Snip snip = space.load(name);

    RequestDispatcher dispatcher;

    // handle preview requests
    if (request.getParameter("preview") != null) {
      request.setAttribute("preview", SnipFormatter.toXML(snip, content));
      dispatcher = request.getRequestDispatcher("/exec/edit");
      dispatcher.forward(request, response);
      return;
    }

    // handle template copy requests (done by the edit servlet!)
    if (request.getParameter("copy.template") != null) {
      dispatcher = request.getRequestDispatcher("/exec/edit");
      dispatcher.forward(request, response);
      return;
    }

    // handle requests that store using their own handler and forward (plugin)
    HttpSession session = request.getSession();
    if (session != null) {
      User user = Application.get().getUser();
      String storeHandler = request.getParameter("store_handler");
      if (authentication.isAuthenticated(user) && (null == snip
                                            || accessController.checkPermission(Application.get().getUser(), AccessController.EDIT_SNIP, snip))) {
        if (null != storeHandler) {
          dispatcher = request.getRequestDispatcher("/plugin/" + storeHandler);
          try {
            dispatcher.forward(request, response);
          } catch (Exception e) {
            LOG.warn("error while forwarding to store handler", e);
            request.setAttribute("error", "snip.store.handler.error");
            request.setAttribute("error_msg", e.getLocalizedMessage());
            dispatcher = request.getRequestDispatcher("/exec/edit");
            dispatcher.forward(request, response);
          }
          return;
        } else {
          // default storage handling
          if (snip != null) {
            snip.setContent(content);
            space.store(snip);
          } else {
            snip = space.create(name, content);
          }
        }
      }
    }

    if (null == snip && !space.exists(name)) {
      response.sendRedirect(RequestGuard.localTarget(request, sanitize(request.getParameter("referer")), config.getSnipUrl(config.getStartSnip())));
      return;
    }

    response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
  }

  private String sanitize(String parameter) {
    if (parameter != null) {
      return parameter.split("[\r\n]")[0];
    }
    return parameter;
  }
}
