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

import org.apache.catalina.Context;
import org.springframework.util.FileSystemUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Tomcat cannot read the tag libraries from a war if the path of the file contains
 * a space or another character that is encoded in URLs, because it encodes the path
 * twice (UriUtil.warToJar). Such a war is unpacked to a temporary directory.
 */
final class UnpackedWar {
  private UnpackedWar() {
  }

  static void use(Context context) {
    File war = context.getDocBase() == null ? null : new File(context.getDocBase());
    if (war == null || !war.isFile() || !war.toURI().toString().contains("%")) {
      return;
    }
    try {
      Path directory = Files.createTempDirectory("snipsnap-war");
      Runtime.getRuntime().addShutdownHook(new Thread(() -> FileSystemUtils.deleteRecursively(directory.toFile())));
      unpack(war, directory);
      context.setDocBase(directory.toString());
    } catch (IOException e) {
      throw new UncheckedIOException("cannot unpack " + war, e);
    }
  }

  static void unpack(File war, Path directory) throws IOException {
    try (JarFile jar = new JarFile(war)) {
      for (JarEntry entry : Collections.list(jar.entries())) {
        Path target = directory.resolve(entry.getName()).normalize();
        if (!target.startsWith(directory)) {
          throw new IOException("not in the directory: " + entry.getName());
        }
        if (entry.isDirectory()) {
          Files.createDirectories(target);
        } else {
          Files.createDirectories(target.getParent());
          try (InputStream in = jar.getInputStream(entry)) {
            Files.copy(in, target);
          }
        }
      }
    }
  }
}
