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

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.util.Encoder;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;


/**
 * Display information about the weblog for
 * really simple discovery,
 * http://archipelago.phrasewise.com/stories/storyReader$1330
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class RsdServlet extends HttpServlet {
  private final SnipSpace space;

  public RsdServlet(SnipSpace space) {
    this.space = space;
  }

  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    Configuration config = Application.get().getConfiguration();
    Snip snip = space.getBlog().getSnip();

    response.setContentType("text/xml; charset=UTF-8");
    response.getWriter().write("""
      <?xml version="1.0" encoding="UTF-8"?>
      <rsd version="1.0" xmlns="http://archipelago.phrasewise.com/rsd">
      <service>
        <engineName>SnipSnap</engineName>
        <engineLink>http://snipsnap.org</engineLink>
        <homePageLink>%1$s</homePageLink>
        <apis>
         <api name="MetaWeblog" preferred="true" apiLink="%2$s" blogID="%3$s"/>
         <api name="Blogger" preferred="false" apiLink="%2$s" blogID="%3$s"/>
        </apis>
      </service>
      </rsd>
      """.formatted(Encoder.escapeAttribute(config.getUrl("/space/" + snip.getNameEncoded())),
      Encoder.escapeAttribute(config.getUrl("/RPC2")), Encoder.escapeAttribute(snip.getName())));
  }
}
