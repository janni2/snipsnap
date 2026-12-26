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
package org.snipsnap.api.app;

import org.radeox.util.logging.Logger;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.api.container.Components;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.api.user.User;
import org.snipsnap.user.UserManagerFactory;
import org.snipsnap.util.ApplicationAwareMap;

import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The application object contains information about current users and other
 * session specific information.
 * @author Stephan J. Schmidt
 * @version $Id: Application.java 1704 2004-07-07 07:47:05Z stephan $
 */
public class Application {
  public final static String OID = "_applicationOid";
  public final static String URL = "_url";
  public final static String REMOTE_ADDRESS = "_remoteAddress";

  private static ApplicationAwareMap<Map<HttpSession, User>> currentUsers = new ApplicationAwareMap<>(HashMap::new);

  private static ThreadLocal<Application> instance = new ThreadLocal<>() {
    protected synchronized Application initialValue() {
      return new Application();
    }
  };

  // TODO make this an application-aware map to get old functionality
  private Map<String, Object> objectStore = new HashMap<>();
  private org.snipsnap.api.user.User user;
  private Configuration config;
  private List<String> log = new ArrayList<>();
  // TODO use private NotificationService notification;
  private Map<String, Object> params;

  public static Application get() {
    Application app = instance.get();
    if (null == app) {
      app = new Application();
      instance.set(app);
    }
    return app;
  }

  public static Application forceGet() {
    instance.set(null);
    return get();
  }

  public static void set(Application application) {
    instance.set(application);
  }

  public void clearLog() {
    log = new ArrayList<>();
  }

  public List<String> getLog() {
    return log;
  }

  public void log(String output) {
    log.add(output);
  }

  public long start() {
    return System.currentTimeMillis();
  }

  public void stop(long start, String output) {
    Logger.log(Logger.PERF, output + " - " + (System.currentTimeMillis() - start));
  }

  public org.snipsnap.api.user.User getUser() {
    return user;
  }

  public void setUser(User user) {
    this.user = user;
  }

  public Map<String, Object> getParameters() {
    return params;
  }

  public void setParameters(Map<String, Object> parameters) {
    this.params = parameters;
  }

  public void setUser(org.snipsnap.api.user.User user, HttpSession session) {
    if (this.user == user) {
      return;
    }

    if (this.user != null) {
      Application.removeCurrentUser(session);
    }
    setUser(user);
    Application.addCurrentUser(user, session);
    if(user.isGuest() || user.isNonUser()) {
      session.setMaxInactiveInterval(120);
    }
    return;
  }

  public static synchronized void addCurrentUser(org.snipsnap.api.user.User user, HttpSession session) {
//    Logger.debug("Binding user to session: "+user+": "+session);
    currentUsers.get().put(session, user);
  }

  public static List<User> getCurrentUsers() {
    List<User> users = new ArrayList<>();
    Iterator<org.snipsnap.api.user.User> iterator = currentUsers.get().values().iterator();
    while (iterator.hasNext()) {
      org.snipsnap.api.user.User user = iterator.next();
      if (!(user.isGuest() || user.isNonUser() || users.contains(user))) {
        users.add(user);
      }
    }
    return users;
  }

  public static List<User> getCurrentNonUsers() {
    List<User> users = new ArrayList<>();
    Iterator<User> iterator = currentUsers.get().values().iterator();
    while (iterator.hasNext()) {
      org.snipsnap.api.user.User user = iterator.next();
      if (user.isNonUser() && !users.contains(user) && !"IGNORE".equals(user.getEmail())) {
        users.add(user);
      }
    }
    return users;
  }

  public static int getGuestCount() {
    int count = 0;
    Iterator<User> iterator = currentUsers.get().values().iterator();
    while (iterator.hasNext()) {
      User user = iterator.next();
      if (user.isGuest() && !user.isNonUser()) {
        count++;
      }
    }
    return count;
  }

  public static synchronized void removeCurrentUser(HttpSession session) {
    if (null == currentUsers || null == session) {
      return;
    }

    String appOid = (String) Application.get().getObject(Application.OID);
    Map<HttpSession, User> currentUsersMap = null;
    if (null != appOid) {
      currentUsersMap = currentUsers.get(appOid);
    } else {
      currentUsersMap = currentUsers.getAll().stream().filter(users -> users.containsKey(session)).findFirst().orElse(null);
    }

    if (null != currentUsersMap && currentUsersMap.containsKey(session)) {
      org.snipsnap.api.user.User user = (org.snipsnap.api.user.User) currentUsersMap.get(session);
      AuthenticationService service = Components.getComponent(AuthenticationService.class);

      if (service.isAuthenticated(user)) {
        Logger.debug("Removing authenticated user from session: " + user);
        user.setLastLogout(user.getLastAccess());
        // we ensure we remove the correct user by setting the OID from the user object
        Application.get().storeObject(Application.OID, user.getApplication());
        UserManagerFactory.getInstance().systemStore(user);
      } else {
        Logger.debug("Removing unauthenticated user from session: " + user);
      }
      currentUsersMap.remove(session);
    } else {
      Logger.warn("Unable to remove current user from session '" + session + "'");
    }
  }

  public void storeObject(String key, Object value) {
    objectStore.put(key, value);
  }

  public Object getObject(String key) {
    return objectStore.get(key);
  }

  public void setConfiguration(Configuration config) {
    this.config = config;
  }

  public Configuration getConfiguration() {
    if (null == config) {
      config = ConfigurationProxy.getInstance();
    }
    return config;
  }
}
