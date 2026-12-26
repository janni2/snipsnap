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
import org.snipsnap.api.snip.SnipLink;

import java.io.IOException;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ImageTest extends SnipTestSupport {
  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
  }

  @Test
  public void testImage() throws IOException {
    StringWriter writer = new StringWriter();
    SnipLink.appendImage(writer, "test", null);
    assertEquals("<img src=\"theme/images/test.png\" alt=\"test\" border=\"0\"/>",
        writer.toString(), "Image without alt is rendered");
  }

  @Test
  public void testImageAlt() throws IOException {
    StringWriter writer = new StringWriter();
    SnipLink.appendImage(writer, "test", "alttext");
    assertEquals("<img src=\"theme/images/test.png\" alt=\"alttext\" border=\"0\"/>",
        writer.toString(), "Image with alt is rendered");
  }

  @Test
  public void testImageAltExtension() throws IOException {
    StringWriter writer = new StringWriter();
    SnipLink.appendImage(writer, "test", "alttext", "jpg");
    assertEquals("<img src=\"theme/images/test.jpg\" alt=\"alttext\" border=\"0\"/>",
        writer.toString(), "Image with alt and extension is rendered");
  }

  @Test
  public void testSnipAttachedImage() throws IOException {
    StringWriter writer = new StringWriter();
    Snip snip = new SnipImpl("test", "test");
    SnipLink.appendImage(writer, snip, "test", "alttext", "jpg", null);
    assertEquals("<img src=\"space/test/test.jpg\" alt=\"alttext\" border=\"0\"/>",
        writer.toString(), "Image without position is rendered");
  }
}
