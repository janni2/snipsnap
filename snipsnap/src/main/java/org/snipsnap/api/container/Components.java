package org.snipsnap.api.container;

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

import org.snipsnap.container.Service;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;


/**
 * Finds components for everything that is not created by Spring itself: snips, macros, labels and pages.
 * Everything else gets them as parameters of its constructor.
 */
public class Components {
  public final static String DEFAULT_ENGINE = "defaultRenderEngine";

  private static volatile ListableBeanFactory factory;

  /** Called once when the application starts. */
  public static void setFactory(ConfigurableListableBeanFactory factory) {
    Components.factory = factory;
    // macros, filters and the like get components by their constructors too
    Service.setFactory(factory::createBean);
  }

  public static <T> T getComponent(Class<T> c) {
    return factory.getBeanProvider(c).getIfAvailable();
  }

  public static Object getComponent(String id) {
    return factory.containsBean(id) ? factory.getBean(id) : null;
  }

}
