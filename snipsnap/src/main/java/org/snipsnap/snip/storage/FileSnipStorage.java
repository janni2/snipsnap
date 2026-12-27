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

package org.snipsnap.snip.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.api.storage.VersionStorage;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.util.SafeFile;
import org.snipsnap.versioning.VersionInfo;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Stores every snip in a directory with its name: the text in one file and everything else in another one. The old
 * versions are in the directory <code>version</code> next to them, the attached files are there too.
 *
 * @author Stephan J. Schmidt
 */
public class FileSnipStorage implements SnipStorage, VersionStorage {
  private static final Logger LOG = LoggerFactory.getLogger(FileSnipStorage.class);

  private static final String METADATA = "metadata.properties";
  private static final String CONTENT = "content.txt";
  private static final String VERSIONS = "version";

  private final SnipSerializer serializer = SnipSerializer.getInstance();

  /** Whether an attached file with this name would replace a file of the snip itself. */
  public static boolean isReserved(String fileName) {
    String name = fileName.toLowerCase(Locale.ROOT);
    return name.startsWith(METADATA) || name.startsWith(CONTENT) || name.matches(VERSIONS + "[. ]*");
  }

  public List<Snip> storageAll(String applicationOid) {
    List<Snip> snips = new ArrayList<>();
    loadAll(Application.get().getConfiguration().getFilePath(applicationOid), snips);
    return snips;
  }

  /** The name of a snip can contain slashes, so there can be snips in every directory. */
  private void loadAll(File directory, List<Snip> snips) {
    try {
      Snip snip = load(directory, "");
      if (null != snip) {
        snips.add(SnipFactory.wrap(snip));
      }
    } catch (IOException | IllegalArgumentException e) {
      LOG.error("unable to load the snip in {}", directory, e);
    }

    File[] files = directory.listFiles(File::isDirectory);
    if (null != files) {
      for (File file : files) {
        loadAll(file, snips);
      }
    }
  }

  public void storageStore(List<Snip> snips) {
    snips.forEach(this::storageStore);
  }

  public void storageStore(Snip snip) {
    File directory = directory(snip);
    rename(directory, ".bck");
    store(snip, directory, "");
  }

  public Snip storageCreate(String name, String content) {
    Snip snip = SnipFactory.createNewSnip(name, content);
    storageStore(snip);
    return SnipFactory.wrap(snip);
  }

  /** Keeps the files with another name. */
  public void storageRemove(Snip snip) {
    rename(directory(snip), ".removed");
  }

  public void storeVersion(Snip snip) {
    store(snip, versions(snip), "-" + snip.getVersion());
  }

  public Snip loadVersion(Snip snip, int version) {
    try {
      return load(versions(snip), "-" + version);
    } catch (IOException | IllegalArgumentException e) {
      LOG.error("unable to load version {} of snip {}", version, snip.getName(), e);
      return null;
    }
  }

  public List<VersionInfo> getVersionHistory(Snip snip) {
    List<VersionInfo> history = new ArrayList<>();
    String[] files = versions(snip).list((directory, name) -> name.matches(CONTENT + "-\\d+"));
    if (null != files) {
      for (String file : files) {
        Snip version = loadVersion(snip, Integer.parseInt(file.substring(CONTENT.length() + 1)));
        if (null != version) {
          VersionInfo info = new VersionInfo();
          info.setVersion(version.getVersion());
          info.setViewCount(version.getViewCount());
          info.setMUser(version.getMUser());
          info.setMTime(version.getMTime());
          info.setSize(version.getContent().length());
          history.add(info);
        }
      }
    }
    history.sort(Comparator.comparingInt(VersionInfo::getVersion).reversed());
    return history;
  }

  private static File directory(Snip snip) {
    return SafeFile.resolve(Application.get().getConfiguration().getFilePath(), snip.getName());
  }

  private static File versions(Snip snip) {
    return new File(directory(snip), VERSIONS);
  }

  /** Returns null if there is no snip in the directory. */
  private Snip load(File directory, String suffix) throws IOException {
    File metadata = new File(directory, METADATA + suffix);
    File content = new File(directory, CONTENT + suffix);
    if (!metadata.isFile() || !content.isFile()) {
      return null;
    }

    Properties properties = new Properties();
    try (InputStream in = Files.newInputStream(metadata.toPath())) {
      properties.load(in);
    }
    Map<String, Object> values = new HashMap<>();
    properties.forEach((name, value) -> values.put((String) name, value));
    String name = properties.getProperty(SnipSerializer.SNIP_NAME);
    return serializer.deserialize(values, SnipFactory.createSnip(name, new String(Files.readAllBytes(content.toPath()), charset())));
  }

  private void store(Snip snip, File directory, String suffix) {
    Properties properties = new Properties();
    properties.putAll(serializer.createSnipMap(snip));
    properties.remove(SnipSerializer.SNIP_CONTENT);
    try {
      Files.createDirectories(directory.toPath());
      try (OutputStream out = Files.newOutputStream(new File(directory, METADATA + suffix).toPath())) {
        properties.store(out, "Properties for " + snip.getName());
      }
      Files.write(new File(directory, CONTENT + suffix).toPath(), String.valueOf(snip.getContent()).getBytes(charset()));
    } catch (IOException e) {
      LOG.error("unable to store snip {}", snip.getName(), e);
    }
  }

  private static void rename(File directory, String suffix) {
    for (String name : List.of(METADATA, CONTENT)) {
      File file = new File(directory, name);
      if (file.exists()) {
        try {
          Files.move(file.toPath(), new File(directory, name + suffix).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
          LOG.error("unable to rename {}", file, e);
        }
      }
    }
  }

  private static Charset charset() {
    String encoding = Application.get().getConfiguration().getEncoding();
    return Charset.forName(null == encoding ? "UTF-8" : encoding);
  }
}
