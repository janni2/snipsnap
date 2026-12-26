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

import jakarta.el.BeanELResolver;
import jakarta.el.ELContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.jsp.JspFactory;

import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Reads the properties of beans in JSP expressions, as Tomcat usually does itself.
 * If it runs on a GraalVM JDK, Tomcat takes a different way that fails for classes
 * of Java, for example for the entries of a map.
 */
class BeanProperties extends BeanELResolver implements ServletContextListener {
  public void contextInitialized(ServletContextEvent event) {
    JspFactory.getDefaultFactory().getJspApplicationContext(event.getServletContext()).addELResolver(this);
  }

  public Object getValue(ELContext context, Object base, Object property) {
    return isBean(base) ? super.getValue(context, base, property) : null;
  }

  public Class<?> getType(ELContext context, Object base, Object property) {
    return isBean(base) ? super.getType(context, base, property) : null;
  }

  public boolean isReadOnly(ELContext context, Object base, Object property) {
    return isBean(base) && super.isReadOnly(context, base, property);
  }

  public void setValue(ELContext context, Object base, Object property, Object value) {
    if (isBean(base)) {
      super.setValue(context, base, property, value);
    }
  }

  /** The others have resolvers of their own, which are asked later. */
  private static boolean isBean(Object base) {
    return base != null && !(base instanceof Map) && !(base instanceof List)
      && !(base instanceof ResourceBundle) && !base.getClass().isArray();
  }
}
