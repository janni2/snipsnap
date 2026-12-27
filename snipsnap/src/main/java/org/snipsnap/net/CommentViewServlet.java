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
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * Load a snip to view.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class CommentViewServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(CommentViewServlet.class);
  private final SnipSpace space;

  public CommentViewServlet(SnipSpace space) {
    this.space = space;
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {

    String name = request.getPathInfo();
    if (null == name) {
      Configuration config = Application.get().getConfiguration();

      response.sendRedirect(config.getUrl("/space/"+Application.get().getConfiguration().getStartSnip()));
      return;
    } else {
      name = name.substring(1);
    }

    Snip snip = space.load(name.replace('+', ' '));
    // Snip does not exist
    if (null == snip) {
      LOG.warn("Snip does not exist: name={}", name);
      snip = space.load("snipsnap-notfound");
    }

    Application app = Application.get();
    Map<String, Object> params = app.getParameters();
    params.put("viewed", snip);
    params.put("RSS", params.get("RSS") + "?snip=" + snip.getNameEncoded());

    request.setAttribute("snip", snip);
    request.setAttribute("URI", request.getRequestURI());
    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/comment.jsp");
    dispatcher.forward(request, response);
  }

}
