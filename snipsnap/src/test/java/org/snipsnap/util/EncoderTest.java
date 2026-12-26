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

package org.snipsnap.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.snip.SnipTestSupport;

import java.io.UnsupportedEncodingException;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class EncoderTest extends SnipTestSupport {

  private final static String UTF8_CHARS = "\u65E5\u672C"; // ?? (nihon)
  private final static String UTF8_ENCODED = "%E6%97%A5%E6%9C%AC";

  String unencodedString = null;
  String encodedString = null;

  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
    System.setProperty("file.encoding", "UTF-8");

    StringBuilder longUnencodedString = new StringBuilder();
    for (int chars = 0; chars < 20; chars++) {
      longUnencodedString.append(UTF8_CHARS);
    }
    unencodedString = longUnencodedString.toString();

    StringBuilder longEncodedString = new StringBuilder();
    for (int chars = 0; chars < 20; chars++) {
      longEncodedString.append(UTF8_ENCODED);
    }
    encodedString = longEncodedString.toString();
  }

  @Test
  public void testUTF8Characters() {
    assertEquals(UTF8_CHARS, unencodedString.substring(0, UTF8_CHARS.length()));
  }

  @Test
  public void testUTF8Encoding() throws UnsupportedEncodingException {
    assertEquals(encodedString,
                 URLEncoderDecoder.encode(unencodedString, "UTF-8"), "String UTF-8 is not correctly encoded");
  }

  @Test
  public void testUTF8Decoding() throws UnsupportedEncodingException {
    assertEquals(unencodedString,
                 URLEncoderDecoder.decode(encodedString, "UTF-8"), "String UTF-8 is not correctly decoded");
  }

  @Test
  public void testCutLength() throws UnsupportedEncodingException {
    assertEquals(unencodedString.substring(0, 7) + "...", SnipLink.cutLength(unencodedString, 10));
  }

  @Test
  public void testCutLengthLink() throws UnsupportedEncodingException {
    assertEquals("<a href=\"space/" + encodedString + "\">" + unencodedString.substring(0, 22) + "...</a>",
                 SnipLink.createLink(unencodedString, SnipLink.cutLength(unencodedString, 25)),
                 "Cutting link text is broken");
  }

}
