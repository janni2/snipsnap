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

package org.snipsnap.snip;

import org.junit.jupiter.api.BeforeEach;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.container.ComponentConfiguration;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class SnipTestSupport {
  public final static String TEST_CONTENT = "Test Content";

  /** For everything that looks up components, those without a storage can be used. */
  public static void startComponents() {
    Components.setFactory(new AnnotationConfigApplicationContext(ComponentConfiguration.class).getBeanFactory());
  }

  @BeforeEach
  protected void setUp() throws Exception {
    // set some basic properties
    Configuration config = ConfigurationProxy.newInstance();
    config.set(Configuration.APP_NAME, "SnipSnap");
    config.set(Configuration.APP_HOST, "snipsnap.org");
    config.set(Configuration.APP_PATH, "");
    Application.get().setConfiguration(config);
  }
}
