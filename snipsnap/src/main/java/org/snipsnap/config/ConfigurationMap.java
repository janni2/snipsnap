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
package org.snipsnap.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Properties;

/**
 * Implementation of a configuration map which is used as storage for configuration parameters.
 * @see Configuration
 * @version $Id$
 */
public class ConfigurationMap {
  private static final Logger LOG = LoggerFactory.getLogger(ConfigurationMap.class);

  private final static String SERVER_VERSION = "snipsnap.server.version";
  private final static String GLOBALS_CONF = "/org/snipsnap/config/globals.conf";
  private final static String DEFAULTS_CONF = "/org/snipsnap/config/defaults.conf";


  // local settings available for a specific instance
  private Properties properties = null;
  private Properties defaults = null;

  // static content, global values
  private static File webInfDir = null;
  private static Properties globals = null;
  private static Properties globalDefaults = null;

  // initialize global defaults and globals itself
  static {
    globalDefaults = new Properties();
    try {
      globalDefaults.load(ConfigurationMap.class.getResourceAsStream(GLOBALS_CONF));
    } catch (IOException e) {
      LOG.error("unable to load global defaults: {}", e.getMessage());
    }
    globals = new Properties(globalDefaults);
  }

  public void setGlobal(String name, String value) {
    ConfigurationMap.globals.setProperty(name, value);
  }

  public String getGlobal(String name) {
    String value = replaceTokens(ConfigurationMap.globals.getProperty(name));
    return "".equals(value) ? null : value;
  }

  public String getGlobalDefault(String name) {
    String value = globalDefaults.getProperty(name);
    return ("".equals(value) ? null : value);
  }


  // get all properties
  public Properties getGlobals() {
    return globals;
  }

  // Globals handling
  public void loadGlobals(InputStream stream) throws IOException {
    ConfigurationMap.globals.load(stream);
  }

  public void storeGlobals(OutputStream stream) throws IOException {
    ConfigurationMap.globals.store(stream, "SnipSnap Globals Configuration $Revision$");
  }

  /**
   * Sets the WEB-INF directory, where information is stored.
   * @param dir
   */
  public void setWebInfDir(File dir) {
    ConfigurationMap.webInfDir = dir;
  }

  /**
   * Returns the configuration directory which is identical to the parent directory of the
   * configuration file or null.
   * @return the configuration directory
   */
  public File getWebInfDir() {
    return ConfigurationMap.webInfDir;
  }

  public String getFileStore() {
    return getFileStore((String)Application.get().getObject(Application.OID)).getPath();
  }

  public File getFileStore(String applicationOid) {
    return new File(getGlobal(Globals.APP_FILE_STORE), applicationOid);
  }

  public String getVersion() {
    String version = System.getProperty(SERVER_VERSION);
    if (null == version) {
      version = getGlobal(SERVER_VERSION);
    }
    return version;
  }

  /**
   * Initialize new configuration map
   * @param init
   */
  public ConfigurationMap(Configuration init) {
    initDefaults();
    webInfDir = init.getWebInfDir();
    properties = (Properties) init.getProperties().clone();
  }

  public ConfigurationMap() {
    initDefaults();
    // instantiate properties with defaults
    properties = (Properties) defaults.clone();
  }

  private void initDefaults() {
    defaults = new Properties();
    try {
      defaults.load(Configuration.class.getResourceAsStream(DEFAULTS_CONF));
    } catch (Exception e) {
      LOG.error("unable to load defaults: {}", e.getMessage());
    }
  }

  /**
   * Stores the configuration in a properties to the stream given.
   * @param stream the output stream to write the configuration to
   * @throws IOException
   */
  public void store(OutputStream stream) throws IOException {
    properties.store(stream, "SnipSnap Configuration $Revision$");
  }

  /**
   * Load configuration from input stream.
   */
  public void load(InputStream stream) throws IOException {
    properties.load(stream);
  }

  /**
   * Set configuration parameter.
   * @param name the configuration parameter name as in Configuration interface
   * @see Configuration
   * @param value the new value
   */
  public void set(String name, String value) {
    properties.setProperty(name, value);
  }

  /**
   * Get configuration parameter. This method ensures that a parameter that is empty
   * (null or null sized string) is returned as NULL.
   * @param name the configuration parameter name as in Configuration interface
   * @see Configuration
   * @return the value of the configuration parameter
   */
  public String get(String name) {
    String value = replaceTokens(properties.getProperty(name));
    return "".equals(value) ? null : value;
  }

  private static String replaceTokens(String value) {
    return null != value && value.contains("%WEBINF%") ? value.replace("%WEBINF%", webInfDir.getPath()) : value;
  }

  public String get(String name, String defaultValue) {
    String value = get(name);
    if (value == null) {
      return defaultValue;
    }
    return value;
  }

  public Properties getProperties() {
    return properties;
  }

  public String getDefault(String name) {
    String value = defaults.getProperty(name);
    return ("".equals(value) ? null : value);
  }

  public File getFilePath(String applicationOid) {
    return new File(getFileStore(applicationOid), "snips");
  }

  public File getFilePath() {
    return getFilePath((String) Application.get().getObject(Application.OID));
  }

  public File getIndexPath() {
    return new File(getFileStore(), "index");
  }

  /**
   * Create a real locale object from the strings in our configuration.
   * @return the locale configured
   */
  public Locale getLocale() {
    String language = get(Configuration.APP_LANGUAGE, "en");
    String country = get(Configuration.APP_COUNTRY, "US");
    return new Locale(language, country);
  }

  public String getPath() {
    if ("true".equals(get(Configuration.APP_REAL_AUTODETECT))) {
      String realPath = get(Configuration.APP_REAL_PATH);
      if (null != realPath) {
        return realPath;
      }
    }
    return getGlobal(Globals.APP_PATH);
  }

  /**
   * Return base url to Snipsnap instance
   */
  public String getUrl() {
    URL url = (URL)Application.get().getObject(Application.URL);
    if(null != url) {
      return url.toExternalForm();
    }

    String prot = get(Configuration.APP_REAL_PROTOCOL, "http");
    String host = get(Configuration.APP_REAL_HOST);
    String port = get(Configuration.APP_REAL_PORT);
    String path = get(Configuration.APP_REAL_PATH);

    if (null == host) {
      host = getGlobal(Globals.APP_HOST);
      port = getGlobal(Globals.APP_PORT);
      path = getGlobal(Globals.APP_PATH);
    }

    StringBuilder tmp = new StringBuilder();
    tmp.append(prot).append("://");
    try {
      tmp.append(host == null || host.length() == 0 /*|| "localhost".equals(host)*/ ? InetAddress.getLocalHost().getHostName() : host);
    } catch (UnknownHostException e) {
      tmp.append(System.getProperty("host", "localhost"));
    }
    if (port != null && !"80".equals(port)) {
      tmp.append(":");
      tmp.append(port);
    }
    tmp.append(path != null ? path : "");
    return tmp.toString();
  }

  /**
   * Returns an external URL to this instance of SnipSnap
   *
   * @param target Path to add to url, e.g. "/exec/"
   */
  public String getUrl(String target) {
    return getUrl() + target;
  }

  /**
   * Returns an external URL of a snip
   * @param snipName Name of the snip
   */
  public String getSnipUrl(String snipName) {
    return getUrl("/space/" + snipName);
  }

  // PERMISSIONS
  public boolean allow(String action) {
    return "allow".equals(get(action));
  }

  public boolean deny(String action) {
    return "deny".equals(get(action));
  }

  public boolean getAllowRegister() {
    return !deny(Configuration.APP_PERM_REGISTER);
  }

  public boolean isConfigured() {
    return "true".equals(properties.getProperty(Configuration.APP_CONFIGURED));
  }

  public boolean isInstalled() {
    return "true".equals(ConfigurationMap.globals.getProperty(Globals.APP_INSTALLED));
  }


  public String toString() {
    StringBuilder result = new StringBuilder();
    result.append("{");
    for (Object key : properties.keySet()) {
      result.append(key).append("=" + properties.get(key)).append(",");
    }
    result.append("}");
    return result.toString();
  }
}
