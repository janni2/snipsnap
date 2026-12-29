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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.api.user.User;

import java.util.HashMap;
import java.util.Map;

/**
 * The application object contains information about current users and other
 * session specific information.
 * @author Stephan J. Schmidt
 * @version $Id: Application.java 1704 2004-07-07 07:47:05Z stephan $
 */
public class Application {
  private static final Logger LOG = LoggerFactory.getLogger(Application.class);

  public final static String URL = "_url";
  public final static String REMOTE_ADDRESS = "_remoteAddress";

  private static ThreadLocal<Application> instance = new ThreadLocal<>() {
    protected synchronized Application initialValue() {
      return new Application();
    }
  };

  private Map<String, Object> objectStore = new HashMap<>();
  private User user;
  private Configuration config;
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

  public long start() {
    return System.currentTimeMillis();
  }

  public void stop(long start, String output) {
    LOG.debug("{} - {}", output, (System.currentTimeMillis() - start));
  }

  public User getUser() {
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
