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
import org.snipsnap.security.AccessController;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;

/**
 * Copy Snips
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class SnipCopyServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(SnipCopyServlet.class);
  private final SnipSpace space;
  private final AccessController controller;

  public SnipCopyServlet(SnipSpace space, AccessController controller) {
    this.space = space;
    this.controller = controller;
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
    doGet(request, response);
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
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

    String name = request.getParameter("snip");

    if (null != request.getParameter("cancel")) {
      response.sendRedirect(config.getSnipUrl(name));
      return;
    }


    if (null != name && space.exists(name)) {
      Snip snip = space.load(name);
      if (request.getParameter("copy") != null) {
        if (!RequestGuard.isPost(request, response)) {
          return;
        }
        if (!controller.checkPermission(Application.get().getUser(), AccessController.COPY_SNIP, snip)) {
          response.sendError(HttpServletResponse.SC_FORBIDDEN);
          return;
        }
        String newName = request.getParameter("name");
        if (newName != null && newName.endsWith("/")) {
          newName = newName.substring(0, newName.length() - 1);
        }
        String[] subsnips = request.getParameterValues("subsnips");

        Snip newSnip = space.copy(snip, newName);
        LOG.info("copied {} to {}", snip.getName(), newSnip.getName());
        for (int s = 0; subsnips != null && s < subsnips.length; s++) {
          String subSnipName = subsnips[s];
          Snip subSnip = space.load(subSnipName);
          if (subSnip != null && subSnipName.startsWith(name)) {
            String newSubSnipName = newName + "/" + subsnips[s].substring(name.length() + 1);
            Snip newSubSnip = space.copy(subSnip, newSubSnipName);
            LOG.info("copied {} to {}", subSnip.getName(), newSubSnip.getName());
          } else {
            LOG.warn("snip does not exist: {}", subsnips[s]);
          }
        }
        response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(newName)));
        return;
      }
      request.setAttribute("name", name);
      request.setAttribute("snip", snip);
      request.setAttribute("subsnips", Arrays.asList(space.match(snip.getName() + "/")));

      RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/copy.jsp");
      dispatcher.forward(request, response);
      return;
    }

    String referer = sanitize(request.getHeader("REFERER"));
    if (referer == null || referer.length() == 0) {
      referer = config.getSnipUrl(config.getStartSnip());
    }
    response.sendRedirect(RequestGuard.localTarget(request, referer, config.getSnipUrl(config.getStartSnip())));
  }

  private String sanitize(String parameter) {
    if (null != parameter) {
      return parameter.split("[\r\n]")[0];
    }
    return parameter;
  }

}
