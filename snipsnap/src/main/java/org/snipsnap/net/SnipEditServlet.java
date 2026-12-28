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

import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.PageType;
import org.snipsnap.api.snip.Snip;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Load a snip to edit. Loads the snip into the request context. In case
 * the snip is newly created put the name into "snip_name".
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class SnipEditServlet extends HttpServlet {
  private final SnipSpace space;

  public SnipEditServlet(SnipSpace space) {
    this.space = space;
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
    doGet(request, response);
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {

    String name = request.getParameter("name");
    String content = PageForm.read(request);

    Snip snip = null;
    if (name != null && space.exists(name)) {
      snip = space.load(name);
    } else {

      // handle new snips (they can get a parent)
      String parent = request.getParameter("parent");
      String parentBefore = request.getParameter("parentBefore");
      if (null == parentBefore) {
        parentBefore = parent;
      }
      request.setAttribute("parent", parent);
      request.setAttribute("parentBefore", parentBefore);
    }

    // set the attributes to transport snip and snip name (used when nonexisting snip)
    request.setAttribute("snip", snip);
    request.setAttribute("snip_name", name);

    if (null == content) {
      content = snip != null ? snip.getContent() : "";
    }
    PageForm form = PageForm.of(content, space);
    boolean started = snip == null && request.getParameter("content") == null;
    if (form.text().isBlank() && (started || request.getParameter("choose.type") != null)) {
      String template = PageType.load(space, form.type()).map(PageType::template).orElse("");
      form = new PageForm(form.type(), form.types(), form.inputs(), template);
    }
    request.setAttribute("form", form);

    String referer = sanitize(request.getParameter("referer"));
    if (null == referer && request.getHeader("REFERER") != null) {
      referer = request.getHeader("REFERER");
    }
    request.setAttribute("referer", referer == null ? "" : referer);

    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/edit.jsp");
    dispatcher.forward(request, response);
  }

  private String sanitize(String parameter) {
    if (parameter != null) {
      return parameter.split("[\r\n]")[0];
    }
    return parameter;
  }
}
