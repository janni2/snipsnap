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

package org.snipsnap.util.mail;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.config.Configuration;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class MailTest {
  private static String getSenderDomain(String mailDomain, String host) {
    // fails if the address of the request is used
    return Mail.getSenderDomain((Configuration) Proxy.newProxyInstance(Configuration.class.getClassLoader(),
      new Class<?>[]{Configuration.class}, (proxy, method, args) -> switch (method.getName()) {
        case "getMailDomain" -> mailDomain;
        case "getRealHost" -> host;
        default -> throw new UnsupportedOperationException(method.getName());
      }));
  }

  @Test
  public void testSenderIsNeverTakenFromTheRequest() {
    assertEquals("mail.example", getSenderDomain("mail.example", "wiki.example"));
    assertEquals("wiki.example", getSenderDomain("", "wiki.example"));
    assertFalse(getSenderDomain(null, null).isEmpty());
  }
}
