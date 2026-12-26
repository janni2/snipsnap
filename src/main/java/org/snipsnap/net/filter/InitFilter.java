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

import org.radeox.util.i18n.ResourceManager;
import org.radeox.util.logging.LogHandler;
import org.radeox.util.logging.Logger;
import org.snipsnap.app.ApplicationManager;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.Globals;
import org.snipsnap.net.admin.ThemeHelper;
import org.snipsnap.container.SessionService;
import org.snipsnap.user.Digest;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.api.container.Components;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * A ServletFilter that takes care of uninstalled web applications and creating the
 * application object and parameter information for servlets down the chain.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class InitFilter implements Filter {
  // private final static String
  private Globals globals = null;
  private final File home;
  private final String configuredKey;
  private final String port;
  private boolean startUpDone = false;

  /**
   * @param home       the directory for configuration and content
   * @param installKey the key for a new installation or an empty string for a random one
   */
  public InitFilter(File home, String installKey, String port) {
    this.home = home;
    this.configuredKey = installKey;
    this.port = port;
  }

  public void init(FilterConfig filterConfig) throws ServletException {
    globals = ConfigurationProxy.getInstance();
    home.mkdirs();
    globals.setWebInfDir(home);
    File configFile = new File(home, "application.conf");
      System.out.println("SnipSnap " + globals.getVersion());
      BufferedReader br = new BufferedReader(new InputStreamReader(getClass().getResourceAsStream("/defaults/copyright.txt")));
      try {
        String line;
        while (null != (line = br.readLine())) {
          System.out.println(line);
        }
      } catch (IOException e) {
        // create copyright output if the copyrights file was not found
        System.out.println("Copyright (c) Fraunhofer Gesellschaft");
        System.out.println("Fraunhofer Institute for Computer Architecture and Software Technology");
        System.out.println("All Rights Reserved. See License Agreement for terms and conditions of use.");
      }

    if (configFile.exists()) {
      try (FileInputStream in = new FileInputStream(configFile)) {
        globals.loadGlobals(in);
      } catch (IOException e) {
        throw new ServletException("unable to load " + configFile, e);
      }
    } else {
      globals.setGlobal(Globals.APP_PORT, port);
    }

    String installKey = globals.getInstallKey();
    if (null == installKey || "".equals(installKey)) {
      globals.setInstallKey("".equals(configuredKey) ? Digest.createRandomKey() : configuredKey);
      System.out.println(">> Your installation key is '" + globals.getInstallKey() + "'");
      System.out.println(">> Remember it, you will need this key to install new instances.");
      try {
        globals.storeGlobals(new FileOutputStream(configFile));
      } catch (Exception e) {
        System.err.println("InitFilter: unable to store install key: " + e.getMessage());
      }
    }

    try {
      ThemeHelper.copyThemes(new File(home, "themes"));
    } catch (IOException e) {
      throw new ServletException("unable to create the themes in " + home, e);
    }

    // initalize logger before starting to load configurations
    String logger = globals.getLogger();
    try {
      Logger.setHandler((LogHandler) Class.forName(logger).newInstance());
    } catch (Exception e) {
      System.err.println("InitFilter: LogHandler not found: " + logger);
    }

    if (!globals.isInstalled()) {
      System.out.println(">> Please finish the installation, visit");
      System.out.println(">> " + "http://localhost:" + port + "/admin/configure?key=" + globals.getInstallKey());
    } else {
      loadApplicationContexts();
    }
    startUpDone = true;
  }

  private void loadApplicationContexts() {
    ApplicationManager appManager = (ApplicationManager) org.snipsnap.api.container.Components.getComponent(ApplicationManager.class);
    Collection prefixes = appManager.getPrefixes();
    Iterator prefixIt = prefixes.iterator();
    org.snipsnap.api.app.Application app = org.snipsnap.api.app.Application.get();
    int okCount = 0;
    boolean weblogsPing = false;
    while (prefixIt.hasNext()) {
      String prefix = (String) prefixIt.next();
      String appOid = appManager.getApplication(prefix);
      app.storeObject(org.snipsnap.api.app.Application.OID, appOid);

      System.out.print(">> Loading: " + prefix + " ");
      Configuration appConfig = ConfigurationProxy.newInstance();
      org.snipsnap.api.snip.SnipSpace space = (SnipSpace) org.snipsnap.api.container.Components.getComponent(SnipSpace.class);
      if (space.exists(Configuration.SNIPSNAP_CONFIG)) {
        Snip configSnip = space.load(Configuration.SNIPSNAP_CONFIG);
        String configContent = configSnip.getContent();
        try {
          appConfig.load(new ByteArrayInputStream(configContent.getBytes()));
          okCount++;
          System.out.print("(" + appConfig.getName() + ", " + appConfig.getUrl() + ")");
        } catch (IOException e) {
          System.out.print("ERROR: " + e.getMessage());
          continue;
        }
        ConfigurationManager.getInstance().addConfiguration(appOid, appConfig);
      } else {
        System.out.print("(NOT CONFIGURED)");
      }
      weblogsPing = appConfig.allow(Configuration.APP_PERM_WEBLOGSPING);
      System.out.println();
    }
    if (weblogsPing) {
      System.out.println(">> WARNING: Weblogs ping is enabled for some instances.\n" +
              ">> This means that SnipSnap sends notifications to hosts on the internet\n" +
              ">> when your weblog changes. To turn this off take a look at the FAQ at\n" +
              ">> http://snipsnap.org/space/faq");
    }
    System.out.println(">> Installation key: " + globals.getInstallKey());
    System.out.println(">> Loaded " + okCount + " instances (" + (prefixes.size() - okCount) + " not configured).");
  }

  public void destroy() {
    //config = null;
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
    org.snipsnap.api.app.Application app = org.snipsnap.api.app.Application.forceGet();
    app.storeObject(org.snipsnap.api.app.Application.REMOTE_ADDRESS, request.getRemoteAddr());
    ConfigurationManager configManager = ConfigurationManager.getInstance();
    ApplicationManager appManager = null;

    // initialize resource manager with the browser locale and fallbacks
    ResourceManager resourceManager = ResourceManager.forceGet();
    resourceManager.setLocale(request.getLocale(), request.getLocales());

    if (globals.isInstalled()) {
      appManager = (ApplicationManager) org.snipsnap.api.container.Components.getComponent(ApplicationManager.class);
    }

    String prefix = "/";
    String appOid = null;

    // we need the path again, to make sure it is encoded correctly
    path = request.getServletPath();
    if (path != null && path.length() > 1) {
      int prefixEnd = path.indexOf("/", 1);
      String checkPrefix = null;
      if (prefixEnd > 1) {
        checkPrefix = path.substring(0, prefixEnd);
      } else {
        checkPrefix = path;
      }
      if (appManager != null && appManager.getPrefixes().contains(checkPrefix)) {
        prefix = checkPrefix;
      }
    }

    Configuration appConfig = null;
    // get application manager and application oid is possible
    if (globals.isInstalled()) {
      appOid = appManager.getApplication(prefix);
      appConfig = configManager.getConfiguration(appOid);
      app.setConfiguration(appConfig);
      app.storeObject(org.snipsnap.api.app.Application.OID, appOid);
    }

    // make sure XML-RPC is handled directly after determining the instance
    if (path.startsWith("/RPC2")) {
      if (globals.isInstalled()) {
        chain.doFilter(request, response);
      } else {
        ((HttpServletResponse) response).sendError(HttpServletResponse.SC_PRECONDITION_FAILED,
                "Please finish database installation first.");
      }
      return;
    }

    // configure the url (base context path) for the current request
    if (appConfig != null && "true".equals(appConfig.getRealAutodetect())) {
      // apache proxies provide the host and port of the original request
      // however, they do not provide the context path, TODO maybe Apache 2
      String xForwardedHost = request.getHeader("X-Forwarded-Host");
      if (xForwardedHost != null) {
        String protocol = appConfig.get(Configuration.APP_REAL_PROTOCOL, "http");
        String contextPath = appConfig.get(Configuration.APP_REAL_PATH, "");

        int colonIndex = xForwardedHost.indexOf(':');
        String host = xForwardedHost;
        if (colonIndex != -1) {
          host = host.substring(0, colonIndex);
          int port = Integer.parseInt(xForwardedHost.substring(colonIndex + 1));
          app.storeObject(org.snipsnap.api.app.Application.URL, new URL(protocol, host, port, contextPath));
        } else {
          app.storeObject(org.snipsnap.api.app.Application.URL, new URL(protocol, host, contextPath));
        }
      } else {
        String protocol = new URL(request.getRequestURL().toString()).getProtocol();
        String host = request.getServerName();
        int port = request.getServerPort();
        String contextPath = request.getContextPath() + ("/".equals(prefix) ? "" : prefix);

        if (port != 80) {
          app.storeObject(org.snipsnap.api.app.Application.URL, new URL(protocol, host, port, contextPath));
        } else {
          app.storeObject(org.snipsnap.api.app.Application.URL, new URL(protocol, host, contextPath));
        }
      }
//      System.out.println("autoconfigured url: " + appConfig.getUrl());
    }

    //System.out.println("appManager: "+appManager+", appConfig="+appConfig+", "+(appConfig != null ? ""+appConfig.isConfigured() : "not configured"));
    // make sure we do not enter the default web application unless it's fully installed
    if (null == appManager || null == appConfig || !appConfig.isConfigured()) {
      if (path == null || !(path.startsWith("/admin") || path.startsWith("/images"))) {
        String queryString = request.getQueryString();
        queryString = (null == queryString || "".equals(queryString) ? "" : queryString + "&") + "prefix=" + prefix;
        ((HttpServletResponse) response).sendRedirect(request.getContextPath() + "/admin/configure?" + queryString);
        return;
      }
    } else {
      if (!"/".equals(prefix)) {
        path = path.substring(prefix.length());
      }

      request.setAttribute(Configuration.APP_PREFIX, prefix);

      session.setAttribute("app", app);
      session.setAttribute("space", org.snipsnap.api.snip.SnipSpaceFactory.getInstance());

      // check for a logged in user
      SessionService service = (SessionService) Components.getComponent(SessionService.class);
      User user = service.getUser(request, (HttpServletResponse) response);
      if(null == user) {
        // someone else did something and is responsible for status codes       
        return;
      }

      app.setUser(user, session);

      Iterator paramIt = request.getParameterMap().keySet().iterator();
      Map paramMap = new HashMap();
      while (paramIt.hasNext()) {
        String key = (String) paramIt.next();
        paramMap.put(key, request.getParameter(key));
      }
      String uri = (String) request.getAttribute("URI");
      if (uri != null) {
        paramMap.put("URI", appConfig.getUrl(uri));
      } else {
        String pathInfo = request.getPathInfo();
        paramMap.put("URI", appConfig.getUrl((path != null ? path : "") +
                (pathInfo != null ? pathInfo : "")));
      }
      paramMap.put("RSS", appConfig.getUrl("/exec/rss"));
      paramMap.put("request", request);
      app.setParameters(paramMap);

      String requested = path + (request.getPathInfo() != null ? request.getPathInfo() : "");
      String target = request.getRequestURI().substring(
              request.getContextPath().length() + ("/".equals(prefix) ? 0 : prefix.length()));
      if (!ReadGuard.check(request, (HttpServletResponse) response, requested, target)) {
        return;
      }
    }

    if (!"/".equals(prefix)) {
      if ("".equals(path)) {
        path = "index.jsp";
      }
      path = SnipLink.encode(path);
      // try to send this request to the real servlets
      RequestDispatcher dispatcher = request.getRequestDispatcher(path);
      if (dispatcher != null) {
        dispatcher.forward(request, response);
        return;
      }
    }

    // apply the chain
    chain.doFilter(request, response);
  }
}
