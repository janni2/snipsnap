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
import org.snipsnap.api.label.Label;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.label.TypeLabel;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.Roles;
import org.snipsnap.util.URLEncoderDecoder;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;

/**
 * Load a snip to view.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class SnipViewServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(SnipViewServlet.class);

  private final static Roles authRoles = new Roles(Roles.AUTHENTICATED);
  private final AuthenticationService authentication;
  private final SnipSpace space;

  public SnipViewServlet(AuthenticationService authentication, SnipSpace space) {
    this.authentication = authentication;
    this.space = space;
  }

  protected void doHead(HttpServletRequest request, HttpServletResponse response)
          throws ServletException, IOException {
    doGet(request, response);
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {

    Configuration config = Application.get().getConfiguration();
    User user = Application.get().getUser();

    if (authentication.isAuthenticated(user)) {
      user.lastAccess();
    }

    // handle the snip name
    String name = request.getPathInfo();
    if (null == name || "/".equals(name)) {
      name = config.getStartSnip();
    } else {
      name = name.substring(1);
    }
    String encodedSpace = config.getEncodedSpace();
    if (encodedSpace != null && encodedSpace.length() > 0) {
      name = name.replace(encodedSpace.charAt(0), ' ');
    }
//    System.out.println("name='"+name+"'");

    // load snip and set attributes for request
    Snip snip = space.load(name);

    String subname = null;
    if (null == snip) {
      // handle attachments
      int slashIndex = name.lastIndexOf('/');
      if (slashIndex != -1) {
        subname = name.substring(slashIndex + 1);
        name = name.substring(0, slashIndex);
        LOG.debug("{}: attachment: {}", name, subname);
      }
      snip = space.load(name);
    }

    request.setAttribute("snip", snip);
//    request.setAttribute("URI", request.getRequestURL().toString());

    if (subname != null && subname.length() > 0) {
      try {
        request.setAttribute(FileDownloadServlet.FILENAME, subname);
        RequestDispatcher dispatcher =
                getServletContext().getNamedDispatcher("org.snipsnap.net.FileDownloadServlet");
        dispatcher.forward(request, response);
        return;
      } catch (ServletException e) {
        // jump to the not found page
        name = name + "/" + subname;
        snip = null;
      }
    }

    // stop special processing for HEAD requests
    if ("HEAD".equals(request.getMethod())) {
      response.setStatus(HttpServletResponse.SC_OK);
      return;
    }

    // Snip does not exist
    if (null == snip) {
      if (config.allow(Configuration.APP_PERM_CREATESNIP)) {
        response.sendRedirect(config.getUrl("/exec/edit?name=" + URLEncoderDecoder.encode(name, config.getEncoding())));
      } else {
        if ("snipsnap-notfound".equals(name)) {
          response.sendError(HttpServletResponse.SC_NOT_FOUND,
                             "Internal Error: could not find snipsnap-notfound page."
                             + "This may indicate that either the installation has failed or the Database is corrupted.");
          return;
        }
        response.sendRedirect(config.getUrl("/space/snipsnap-notfound?name=" + URLEncoderDecoder.encode(name, config.getEncoding())));
      }
      return;
    }

    String viewHandler = null;
    String type = null;
    Collection<Label> mimeTypes = snip.getLabels().getLabels("TypeLabel");
    if (!mimeTypes.isEmpty()) {
      for (Label label : mimeTypes) {
        TypeLabel typeLabel = (TypeLabel) label;
        viewHandler = typeLabel.getViewHandler();
        // search for default handler if non found
        if (null == viewHandler) {
          viewHandler = TypeLabel.getViewHandler(typeLabel.getTypeValue());
        }

        if (null != viewHandler) {
          type = typeLabel.getTypeValue();
          request.setAttribute("view_handler", viewHandler);
          request.setAttribute("mime_type", type);
          break;
        }
      }
    }

    Application app = Application.get();
    Map<String, Object> params = app.getParameters();
    params.put("viewed", snip);
    params.put("RSS", params.get("RSS") + "?snip=" + snip.getNameEncoded());

    snip.handle(request);
    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/snip.jsp");
    dispatcher.forward(request, response);
  }
}
