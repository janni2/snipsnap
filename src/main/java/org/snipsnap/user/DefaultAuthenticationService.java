package org.snipsnap.user;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import java.util.Locale;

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

public class DefaultAuthenticationService implements AuthenticationService {
  private UserStorage storage;
  private final LoginThrottle throttle;

  public DefaultAuthenticationService(UserStorage storage, LoginThrottle throttle) {
    this.storage = storage;
    this.throttle = throttle;
  }

  public org.snipsnap.api.user.User authenticate(String login, String passwd) {
    if (login == null || login.length() == 0) {
      return null;
    }
    User user = storage.storageLoad(login);
    String name = getName(login, user);
    String address = getAddress();
    if (!throttle.start(name, address)) {
      return null;
    }

    //@TODO split authenticate and lastLogin
    if (null != user && PasswordHash.matches(passwd, user.getPasswd())) {
      if (PasswordHash.needsUpgrade(user.getPasswd())) {
        user.setPasswd(passwd);
      }
      user.lastLogin();
      storage.storageStore(user);
      throttle.succeeded(name, address);
      return user;
    } else {
      throttle.failed(name, address, passwd);
      return null;
    }
  }

  public boolean isBlocked(String login) {
    return login != null && throttle.isBlocked(getName(login, storage.storageLoad(login)), getAddress());
  }

  /** A database may find the same user with different spellings. */
  private static String getName(String login, User user) {
    return (user != null ? user.getLogin() : login).toLowerCase(Locale.ROOT);
  }

  private static String getAddress() {
    return (String) Application.get().getObject(Application.REMOTE_ADDRESS);
  }

  /** Used for password-less login, i.e. X509Certificate
  */
  public User authenticate(String login) {
    User user = storage.storageLoad(login);

    //@TODO split authenticate and lastLogin
    if (null != user) {
      user.lastLogin();
      storage.storageStore(user);
      return user;
    } else {
      return null;
    }
  }

  public boolean isAuthenticated(User user) {
    return user != null && !(user.isGuest() || user.isNonUser());
  }
}
