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
import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;

import java.io.StringWriter;
import java.io.IOException;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

public class SnipPathTest extends SnipTestSupport {
  private StringWriter writer;
  private SnipSpace emptySpace;

  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
    writer = new StringWriter();
    emptySpace = (SnipSpace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{SnipSpace.class},
      (proxy, method, args) -> {
        assertEquals("exists", method.getName());
        return false;
      });
  }

  @Test
  public void testPathWithoutSnips() {
    Snip snip = new SnipImpl("SWT/Stephan/Students", "Test Content");
    try {
      snip.getPath().append(writer, emptySpace);
    } catch (IOException e) {
      fail("Exception thrown "+e.getMessage());
    }
    assertEquals("<a href=\"space/start\">start</a> > SWT > Stephan > Students", writer.getBuffer().toString(),
        "Path without existing snips");
  }

  @Test
  public void testNamesAreText() throws IOException {
    new SnipImpl("<b>one</b>/<i>two</i>", "text").getPath().append(writer, emptySpace);
    String html = writer.toString().replaceFirst("<a href=\"space/start\">start</a>", "");
    assertFalse(html.contains("<"), html);
  }
}

