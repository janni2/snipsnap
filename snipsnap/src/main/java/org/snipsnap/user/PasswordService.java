package org.snipsnap.user;

import org.snipsnap.api.storage.UserStorage;

import java.util.Map;
import java.util.HashMap;

import org.snipsnap.api.user.User;

/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002-2003 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free SoftSware Foundation; either version 2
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

public class PasswordService {
  private UserStorage storage;
  private static final long VALID_MILLIS = 60 * 60 * 1000;

  private final Map<String, Request> authKeys = new HashMap<>();

  private static class Request {
    final String login;
    final long expires = System.currentTimeMillis() + VALID_MILLIS;

    Request(String login) {
      this.login = login;
    }
  }

  public PasswordService(UserStorage storage) {
    this.storage = storage;
  }

  public synchronized String getPassWordKey(User user) {
    long now = System.currentTimeMillis();
    // forget expired keys and older keys of the same user
    authKeys.values().removeIf(r -> r.expires < now || r.login.equals(user.getLogin()));
    String key = Digest.createRandomKey();
    authKeys.put(key, new Request(user.getLogin()));
    return key;
  }

  public synchronized User changePassWord(String key, String passwd) {
    if (passwd == null || passwd.length() == 0) {
      return null;
    }
    Request request = authKeys.remove(key);
    if (null == request || request.expires < System.currentTimeMillis()) {
      return null;
    }
    User user = storage.storageLoad(request.login);
    if (user != null) {
      user.setPasswd(passwd);
      storage.storageStore(user);
    }
    return user;
  }
}
