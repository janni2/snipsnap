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

package org.snipsnap.snip.name;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PathRemoveFormatterTest {
  private NameFormatter formatter;

  @BeforeEach
  protected void setUp() throws Exception {
    formatter = new PathRemoveFormatter();
  }

  @Test
  public void testNameIsCapitalized() {
    assertEquals("test", formatter.format("/path1/path2/test"), "Path is removed");
  }

  @Test
  public void testLastSlashRemoved() {
    assertEquals("test", formatter.format("test/"), "Last slash is removed");
  }

  @Test
  public void testUsesParent() {
    formatter.setParent( new NameFormatter() {
      public void setParent(NameFormatter parent) {
      }

      public String format(String name) {
        return "XXX";
      }
    });
    assertEquals("XXX", formatter.format("test"), "Parent formatter is used");
  }
}