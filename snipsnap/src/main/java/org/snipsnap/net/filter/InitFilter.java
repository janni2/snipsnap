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
package org.snipsnap.net.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.radeox.util.i18n.ResourceManager;
import org.snipsnap.api.app.Application;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.Globals;
import org.snipsnap.container.SessionService;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.container.Component;
import org.snipsnap.user.AuthenticationService;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.ObjectProvider;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * A ServletFilter that takes care of uninstalled web applications and creating the
 * application object and parameter information for servlets down the chain.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class InitFilter implements Filter {
  private static final Logger LOG = LoggerFactory.getLogger(InitFilter.class);

  private Globals globals = null;
  private final File home;
  private final String configuredKey;
  private final String port;
  private final ObjectProvider<Component> plugins;
  private final ObjectProvider<ConfigurationManager> configurations;
  private final ObjectProvider<SnipSpace> space;
  private final ObjectProvider<SessionService> sessions;
  private final ObjectProvider<AuthenticationService> authentication;
  private boolean startUpDone = false;
  private volatile boolean pluginsStarted = false;

  /**
   * @param home       the directory for configuration and content
   * @param installKey the key for a new installation or an empty string for a random one
   * @param components this filter runs before the installation, when there are no components yet
   */
  public InitFilter(File home, String installKey, String port, BeanFactory components) {
    this.home = home;
    this.configuredKey = installKey;
    this.port = port;
    plugins = components.getBeanProvider(Component.class);
    configurations = components.getBeanProvider(ConfigurationManager.class);
    space = components.getBeanProvider(SnipSpace.class);
    sessions = components.getBeanProvider(SessionService.class);
    authentication = components.getBeanProvider(AuthenticationService.class);
  }

  public void init(FilterConfig filterConfig) throws ServletException {
    globals = ConfigurationProxy.getInstance();
    new Startup(home, configuredKey, port, configurations, space).run(globals);
    startUpDone = true;
  }

  /** Not every image is in the HTML, a diagram can load some of its own. */
  static String ownImagesOnly(String url) {
    // pages use the configured address, that may be another one than the browser uses
    return "img-src 'self' data: " + URI.create(url).resolve("/");
  }

  /** What macros and pages can ask for. */
  private static Map<String, Object> getParameters(HttpServletRequest request, String path, Configuration config) {
    Map<String, Object> parameters = new HashMap<>();
    request.getParameterMap().forEach((name, values) -> parameters.put(name, values[0]));
    String uri = (String) request.getAttribute("URI");
    if (null == uri) {
      uri = (path != null ? path : "") + (request.getPathInfo() != null ? request.getPathInfo() : "");
    }
    parameters.put("URI", config.getUrl(uri));
    parameters.put("RSS", config.getUrl("/exec/rss"));
    parameters.put("request", request);
    return parameters;
  }

  /** Nobody else asks for the components of plugins. */
  private void startPlugins() {
    if (!pluginsStarted) {
      synchronized (this) {
        if (!pluginsStarted) {
          plugins.forEach(plugin -> LOG.debug("started {}", plugin));
          pluginsStarted = true;
        }
      }
    }
  }

  public void destroy() {
  }

  public void doFilter(ServletRequest req, ServletResponse response, FilterChain chain) throws IOException, ServletException {
    // make sure it's an http servlet request
    HttpServletRequest request = (HttpServletRequest) req;

    if (!startUpDone) {
      ((HttpServletResponse) response).sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
              "Startup in progress, please wait ...");
      return;
    }

    String path = request.getServletPath();

    HttpSession session = request.getSession();
    Application app = Application.forceGet();
    app.storeObject(Application.REMOTE_ADDRESS, request.getRemoteAddr());

    // initialize resource manager with the browser locale and fallbacks
    ResourceManager resourceManager = ResourceManager.forceGet();
    resourceManager.setLocale(request.getLocale(), request.getLocales());

    Configuration config = null;
    if (globals.isInstalled()) {
      startPlugins();
      config = configurations.getObject().get();
    }
    app.setConfiguration(config);

    // configure the url (base context path) for the current request
    if (config != null && "true".equals(config.getRealAutodetect())) {
      app.storeObject(Application.URL, RequestAddress.of(request, config));
    }

    // make sure XML-RPC is handled directly after determining the address
    if (path.startsWith("/RPC2")) {
      if (config != null) {
        chain.doFilter(request, response);
      } else {
        ((HttpServletResponse) response).sendError(HttpServletResponse.SC_PRECONDITION_FAILED,
                "Please finish the installation first.");
      }
      return;
    }

    // make sure we do not enter the default web application unless it's fully installed
    if (null == config || !config.isConfigured()) {
      if (path == null || !(path.startsWith("/admin") || path.startsWith("/images"))) {
        String query = request.getQueryString();
        ((HttpServletResponse) response).sendRedirect(
          request.getContextPath() + "/admin/configure" + (null == query ? "" : "?" + query));
        return;
      }
    } else {
      if (!config.allow(Configuration.APP_PERM_EXTERNALIMAGES)) {
        ((HttpServletResponse) response).setHeader("Content-Security-Policy", ownImagesOnly(config.getUrl()));
      }

      session.setAttribute("app", app);
      session.setAttribute("space", space.getObject());

      // check for a logged in user
      User user = sessions.getObject().getUser(request, (HttpServletResponse) response);
      if(null == user) {
        // someone else did something and is responsible for status codes       
        return;
      }

      app.setUser(user, session);

      app.setParameters(getParameters(request, path, config));

      String requested = path + (request.getPathInfo() != null ? request.getPathInfo() : "");
      String target = request.getRequestURI().substring(request.getContextPath().length());
      if (!ReadGuard.check(request, (HttpServletResponse) response, requested, target, authentication)) {
        return;
      }
    }

    // apply the chain
    chain.doFilter(request, response);
  }
}
