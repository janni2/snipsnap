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
import org.snipsnap.security.AccessController;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.label.Label;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.label.LabelManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;


/**
 * Adding a label to a snip
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class StoreLabelServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(StoreLabelServlet.class);
  private final LabelManager manager;
  private final AccessController controller;
  private final SnipSpace space;

  public StoreLabelServlet(LabelManager manager, AccessController controller, SnipSpace space) {
    this.manager = manager;
    this.controller = controller;
    this.space = space;
  }

  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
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

    storeLabel(request, response);
  }

  private void storeLabel(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
    Configuration config = Application.get().getConfiguration();

    String snipName = request.getParameter("snipname");

    // cancel pressed
    if (null != request.getParameter("cancel")) {
      response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(snipName)));
      return;
    }

    if (null == request.getParameter("back")) {
      Snip snip = space.load(snipName);
      String labelType = request.getParameter("labeltype");

      Label label = null;
      if (null != labelType && canEdit(controller, snip)) {
        label = manager.getLabel(labelType);
        if (null == label) {
          response.sendError(HttpServletResponse.SC_BAD_REQUEST, "unknown label type");
          return;
        }
        handleLabel(label, request);
        snip.getLabels().addLabel(label);
        space.store(snip);
      }
    }

    response.sendRedirect(config.getUrl("/exec/labels?snipname=" + SnipLink.encode(snipName)));
  }

  static boolean canEdit(AccessController controller, Snip snip) {
    return snip != null && controller.checkPermission(Application.get().getUser(), AccessController.EDIT_SNIP, snip);
  }

  private void handleLabel(Label label, HttpServletRequest request) {
    Map<String, String> params = new HashMap<>();
    for (String name : request.getParameterMap().keySet()) {
      params.put(name, request.getParameter(name));
    }
    label.handleInput(params);
  }
}
