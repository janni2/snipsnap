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

import jakarta.servlet.GenericServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServlet;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;

import java.io.IOException;

/**
 * Creates the real servlet with the first request. The components its constructor
 * asks for do not exist before SnipSnap is installed.
 */
class LazyServlet extends GenericServlet {
  private final Class<? extends HttpServlet> type;
  private final transient AutowireCapableBeanFactory components;
  private transient volatile HttpServlet servlet;

  LazyServlet(Class<? extends HttpServlet> type, AutowireCapableBeanFactory components) {
    this.type = type;
    this.components = components;
  }

  @Override
  public void service(ServletRequest request, ServletResponse response) throws ServletException, IOException {
    getServlet().service(request, response);
  }

  /** Tomcat calls init() before the filters, but InitFilter has to come first. */
  private HttpServlet getServlet() throws ServletException {
    if (servlet == null) {
      synchronized (this) {
        if (servlet == null) {
          HttpServlet created = components.createBean(type);
          created.init(getServletConfig());
          servlet = created;
        }
      }
    }
    return servlet;
  }

  @Override
  public void destroy() {
    if (servlet != null) {
      servlet.destroy();
    }
  }
}
