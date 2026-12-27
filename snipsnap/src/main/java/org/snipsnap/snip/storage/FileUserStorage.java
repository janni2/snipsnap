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
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;
import org.snipsnap.util.SafeFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Stores every user in a file with the name of the login.
 *
 * @author Stephan J. Schmidt
 */
public class FileUserStorage implements UserStorage {
  private static final Logger LOG = LoggerFactory.getLogger(FileUserStorage.class);

  private static final String SUFFIX = ".properties";

  private final UserSerializer serializer = UserSerializer.getInstance();

  public void storageStore(User user) {
    File file = file(user.getLogin());
    rename(file, ".bck");
    store(user, file);
  }

  public User storageCreate(String login, String passwd, String email) {
    File file = file(login);
    User user = new User(login, passwd, email);
    Timestamp now = new Timestamp(System.currentTimeMillis());
    user.setCTime(now);
    user.setMTime(now);
    user.setLastLogin(now);
    user.setLastAccess(now);
    user.setLastLogout(now);
    user.setApplication((String) Application.get().getObject(Application.OID));
    store(user, file);
    return user;
  }

  /** Keeps the file with another name. */
  public void storageRemove(User user) {
    rename(file(user.getLogin()), ".removed");
  }

  public int storageUserCount() {
    return storageAll().size();
  }

  public User storageLoad(String login) {
    if (null == login) {
      return null;
    }
    try {
      File file = file(login);
      // quite normal, every link in a page may be the name of a user
      return file.isFile() ? load(file) : null;
    } catch (IllegalArgumentException e) {
      LOG.warn("refused to load a user: {}", String.valueOf(e.getMessage()).replaceAll("\\p{Cntrl}", " "));
      return null;
    }
  }

  public List<User> storageAll() {
    List<User> users = new ArrayList<>();
    File[] files = directory().listFiles((directory, name) -> name.endsWith(SUFFIX));
    if (null != files) {
      for (File file : files) {
        User user = load(file);
        if (null != user) {
          users.add(user);
        }
      }
    }
    return users;
  }

  private static File directory() {
    return new File(Application.get().getConfiguration().getFileStore(), "users");
  }

  private static File file(String login) {
    return SafeFile.resolve(directory(), login + SUFFIX);
  }

  private User load(File file) {
    Properties properties = new Properties();
    try (InputStream in = Files.newInputStream(file.toPath())) {
      properties.load(in);
      Map<String, Object> values = new HashMap<>();
      properties.forEach((name, value) -> values.put((String) name, value));
      return serializer.deserialize(values, new User());
    } catch (IOException | RuntimeException e) {
      LOG.error("cannot load user {}", file.getName(), e);
      return null;
    }
  }

  private void store(User user, File file) {
    Properties properties = new Properties();
    properties.putAll(serializer.createUserMap(user));
    try {
      Files.createDirectories(file.getParentFile().toPath());
      try (OutputStream out = Files.newOutputStream(file.toPath())) {
        properties.store(out, "");
      }
    } catch (IOException e) {
      LOG.error("cannot store user {}", user.getLogin(), e);
    }
  }

  private static void rename(File file, String suffix) {
    if (file.exists()) {
      try {
        Files.move(file.toPath(), new File(file.getPath() + suffix).toPath(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException e) {
        LOG.error("cannot rename {}", file, e);
      }
    }
  }
}
