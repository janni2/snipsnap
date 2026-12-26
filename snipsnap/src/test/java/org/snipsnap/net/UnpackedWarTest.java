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

import junit.framework.TestCase;
import org.apache.catalina.core.StandardContext;
import org.springframework.util.FileSystemUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public class UnpackedWarTest extends TestCase {
  private Path directory;

  protected void setUp() throws Exception {
    directory = Files.createTempDirectory("snipsnap-test");
  }

  protected void tearDown() {
    FileSystemUtils.deleteRecursively(directory.toFile());
  }

  public void testWarInPathWithSpaceIsUnpacked() throws Exception {
    File war = createWar("with space.war", "WEB-INF/snipsnap.tld");
    StandardContext context = new StandardContext();
    context.setDocBase(war.getPath());
    UnpackedWar.use(context);
    Path unpacked = new File(context.getDocBase()).toPath();
    assertEquals("content", Files.readString(unpacked.resolve("WEB-INF/snipsnap.tld")));
  }

  public void testFilesStayInTheDirectory() throws Exception {
    File war = createWar("evil.war", "../outside.txt");
    try {
      UnpackedWar.unpack(war, Files.createDirectory(directory.resolve("target")));
      fail("file outside of the directory");
    } catch (IOException expected) {
      assertFalse(Files.exists(directory.resolve("outside.txt")));
    }
  }

  private File createWar(String name, String entry) throws IOException {
    File war = directory.resolve(name).toFile();
    try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(war.toPath()))) {
      out.putNextEntry(new JarEntry(entry));
      out.write("content".getBytes());
    }
    return war;
  }
}
