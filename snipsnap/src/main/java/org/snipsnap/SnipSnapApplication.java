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

package org.snipsnap;

import org.snipsnap.container.ComponentConfiguration;
import org.snipsnap.net.WebConfiguration;
import org.snipsnap.security.SecurityConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Starts SnipSnap with an embedded web server.
 * <p>
 * There is no component scan: {@link ComponentConfiguration} has a list of all components.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({WebConfiguration.class, SecurityConfiguration.class, ComponentConfiguration.class})
public class SnipSnapApplication {
  public static void main(String[] args) {
    SpringApplication.run(SnipSnapApplication.class, args);
  }
}
