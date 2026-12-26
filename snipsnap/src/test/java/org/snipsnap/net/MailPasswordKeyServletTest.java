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

import org.junit.jupiter.api.Test;
import org.snipsnap.api.config.Configuration;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MailPasswordKeyServletTest {
  private static String getContent(String autodetect, String host) {
    Configuration configuration = (Configuration) Proxy.newProxyInstance(Configuration.class.getClassLoader(),
      new Class<?>[]{Configuration.class}, (proxy, method, args) -> switch (method.getName()) {
        case "getRealAutodetect" -> autodetect;
        case "getRealHost" -> host;
        case "getUrl" -> "http://" + (host == null ? "evil.example" : host) + args[0];
        default -> throw new UnsupportedOperationException(method.getName());
      });
    return MailPasswordKeyServlet.getContent(configuration, "KEY");
  }

  @Test
  public void testLinkNeedsConfiguredAddress() {
    assertTrue(getContent("false", "wiki.example").contains("http://wiki.example/exec/changepass.jsp?key=KEY"));
  }

  @Test
  public void testAddressOfTheRequestIsNotUsed() {
    for (String content : new String[]{getContent("true", null), getContent("true", "wiki.example"), getContent("false", null)}) {
      assertFalse(content.contains("http"), content);
      assertTrue(content.contains("KEY"), content);
    }
  }
}
