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

import org.snipsnap.security.AccessController;
import org.radeox.util.logging.Logger;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.snip.SnipSpaceFactory;
import org.snipsnap.api.label.Label;
import org.snipsnap.snip.label.LabelManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;


/**
 * Adding a label to a snip
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class StoreLabelServlet extends HttpServlet {

  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    org.snipsnap.api.config.Configuration config = Application.get().getConfiguration();
    // If this is not a multipart/form-data request continue
    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      try {
        request = new MultipartWrapper(request, config.getEncoding() != null ? config.getEncoding() : "UTF-8");
      } catch (IllegalArgumentException e) {
        Logger.warn("AddLabelServlet: multipart/form-data wrapper:" + e.getMessage());
      }
    }

    storeLabel(request, response);
  }

  private void storeLabel(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
    org.snipsnap.api.config.Configuration config = org.snipsnap.api.app.Application.get().getConfiguration();

    String snipName = request.getParameter("snipname");

    // cancel pressed
    if (null != request.getParameter("cancel")) {
      response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(snipName)));
      return;
    }

    if (null == request.getParameter("back")) {
      Snip snip = ((SnipSpace) Components.getComponent(org.snipsnap.api.snip.SnipSpace.class)).load(snipName);
      String labelType = request.getParameter("labeltype");

      org.snipsnap.api.label.Label label = null;
      if (null != labelType && canEdit(snip)) {
        LabelManager manager = (LabelManager) Components.getComponent(LabelManager.class);
        label = manager.getLabel(labelType);
        if (null == label) {
          response.sendError(HttpServletResponse.SC_BAD_REQUEST, "unknown label type");
          return;
        }
        handleLabel(label, request);
        snip.getLabels().addLabel(label);
        SnipSpaceFactory.getInstance().store(snip);
      }
    }

    response.sendRedirect(config.getUrl("/exec/labels?snipname=" + SnipLink.encode(snipName)));
  }

  static boolean canEdit(Snip snip) {
    AccessController controller = (AccessController) Components.getComponent(AccessController.class);
    return snip != null && controller.checkPermission(Application.get().getUser(), AccessController.EDIT_SNIP, snip);
  }

  private void handleLabel(org.snipsnap.api.label.Label label, HttpServletRequest request) {
    Map params = new HashMap();
    Enumeration enumeration = request.getParameterNames();
    while (enumeration.hasMoreElements()) {
      String name = (String) enumeration.nextElement();
      params.put(name, request.getParameter(name));
    }
    label.handleInput(params);
  }
}
