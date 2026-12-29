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

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.util.Encoder;

import java.io.IOException;

/**
 * Says which version of SnipSnap is running, "really simple version protocol".
 *
 * @author Stephan J. Schmidt
 */
public class VersionServlet extends HttpServlet {
  private final Configuration config;

  public VersionServlet(Configuration config) {
    this.config = config;
  }

  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    response.setContentType("text/xml; charset=UTF-8");
    response.getWriter().write("""
      <?xml version="1.0" encoding="UTF-8"?>
      <rsv version="0.1">
        <engineName>SnipSnap</engineName>
        <engineLink>http://snipsnap.org</engineLink>
        <engineVersion>%s</engineVersion>
      </rsv>
      """.formatted(Encoder.escape(config.getVersion())));
  }
}
