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

import java.io.File;
import java.io.IOException;

/** Resolves names that come from users to files, without letting them leave the base directory. */
public class SafeFile {
  public static File resolve(File base, String name) {
    File file = new File(base, name);
    try {
      String root = base.getCanonicalPath();
      String path = file.getCanonicalPath();
      if (name.indexOf('\0') == -1 && (path.equals(root) || path.startsWith(root + File.separator))) {
        return file;
      }
    } catch (IOException e) {
      // not a valid file name, refuse it below
    }
    throw new IllegalArgumentException("illegal name: " + name);
  }
}
