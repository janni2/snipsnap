/*            Compent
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
package org.snipsnap.user;

import org.snipsnap.api.storage.UserStorage;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

import org.snipsnap.api.user.User;
import org.snipsnap.security.AccessKeyStorage;

/**
 * User manager handles all register, creation and authentication of users.
 * Default user manager uses a UserStorage component for storage
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class DefaultUserManager implements UserManager {
  // Number of users, -1 if it is not known yet
  private int count = -1;

  // Storage from where to load users
  private UserStorage storage;
  private final AccessKeyStorage keys;

  public DefaultUserManager(UserStorage storage, AccessKeyStorage keys) {
    this.storage = storage;
    this.keys = keys;
  }

  /**
   * Get all users in the system
   *
   * @return
   */
  public List<User> getAll() {
    return storage.storageAll();
  }

  /**
   * Get the number of users in the system
   * @return
   */
  public synchronized int getUserCount() {
    if (-1 == count) {
      count = storage.storageUserCount();
    }
    return count;
  }

  private synchronized void forgetCount() {
    count = -1;
  }

  /**
   * Create a new user
   *
   * @param login Login for the user
   * @param passwd Password for the user
   * @param email Email for the user
   * @return
   */
  public User create(String login, String passwd, String email) {
    User user = storage.storageCreate(login, passwd, email);
    forgetCount();
    return user;
  }

  /**
   * Store user
   *
   * @param user User to store
   */
  public void store(User user) {
    user.setMTime(new Timestamp(new Date().getTime()));
    storage.storageStore(user);
    return;
  }

  public void loggedOut(User user) {
    User current = storage.storageLoad(user.getLogin());
    if (current != null) {
      current.setLastAccess(user.getLastAccess());
      current.setLastLogout(user.getLastAccess());
      storage.storageStore(current);
    }
  }

  /**
   * Stores the user but does not change
   * user data (like last modified time)
   *
   * @param user User to store
   */
  public void systemStore(User user) {
    storage.storageStore(user);
    return;
  }

  /**
   * Remove user from system
   *
   * @param user User to remove
   */
  public void remove(User user) {
    // Add to missing list
    storage.storageRemove(user);
    // somebody else may get the same name later
    keys.loadAll(user.getLogin()).forEach(key -> keys.remove(key.id()));
    forgetCount();
    return;
  }

  /**
   * Test if an user in the system exists
   *
   * @param login Login of the user to test
   * @return
   */
  public boolean exists(String login) {
    // Cache this with an interceptor
    // Read from missing list
    return (null != storage.storageLoad(login));
  }

  /**
   * Load user from backend
   *
   * @param login Login of the user to load
   * @return
   */
  public User load(String login) {
    return storage.storageLoad(login);
  }
}
