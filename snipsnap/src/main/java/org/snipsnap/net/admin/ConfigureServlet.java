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
package org.snipsnap.net.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.net.filter.RequestGuard;
import org.snipsnap.user.Digest;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.user.User;
import org.snipsnap.app.ApplicationManager;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.InitializeDatabase;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.*;
import java.net.URL;
import java.util.*;

/**
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class ConfigureServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(ConfigureServlet.class);

  protected final static String ATT_PREFIX = "prefix";
  protected final static String ATT_KEY = "key";
  protected final static String ATT_APPLICATION = "app";
  protected final static String ATT_CONFIG = "newconfig";
  protected final static String ATT_GLOBAL_CONFIG = "global";
  protected final static String ATT_VALIDATOR = "validator";
  protected final static String ATT_ADVANCED = "advanced";
  protected final static String ATT_DEFAULTS = "defaults";
  protected final static String ATT_USAGE = "usage";
  protected final static String ATT_FINISH = "finish";
  protected final static String ATT_STEPS = "steps";
  protected final static String ATT_STEP = "step";
  protected final static String ATT_ERRORS = "errors";
  protected final static String ATT_USER = "configuser";

  protected final static String STEP_LOGIN = "login";

  protected final static String STEP_APPLICATION = "application";
  protected final static String STEP_THEME = "theme";
  protected final static String STEP_ADMINISTRATOR = "administrator";
  protected final static String STEP_LOCALIZATION = "localization";
  protected final static String STEP_PERMISSIONS = "permissions";
  protected final static String STEP_MAIL = "mail";
  protected final static String STEP_MOBLOG = "moblog";
  protected final static String STEP_PROXY = "proxy";
  protected final static String STEP_DATABASE = "database";
  protected final static String STEP_EXPERT = "expert";
  protected final static String STEP_FINISH = "finish";

  protected final static String STEP_IMPORT = "import";
  protected final static String STEP_EXPORT = "export";
  protected final static String STEP_USERS = "users";
  protected final static String STEP_SEARCH = "search";
  protected final static String STEP_MAINTENANCE = "maintenance";

  private final static List<String> LOGIN_STEPS = Arrays.asList(new String[]{
          STEP_LOGIN
  });

  private final static List<String> BASIC_STEPS = Arrays.asList(new String[]{
          STEP_ADMINISTRATOR,
          STEP_APPLICATION,
          STEP_FINISH,
  });

  private final static List<String> EXPERT_STEPS = Arrays.asList(new String[]{
          STEP_THEME,
          STEP_LOCALIZATION,
          STEP_PERMISSIONS,
          STEP_MAIL,
          STEP_MOBLOG,
          STEP_PROXY,
          STEP_EXPERT,
  });

  private final static List<String> CONFIG_STEPS = Arrays.asList(new String[]{
          STEP_USERS,
          STEP_IMPORT,
          STEP_EXPORT,
          STEP_SEARCH,
          STEP_MAINTENANCE
  });

  public final static List<Class<? extends SetupHandler>> HANDLERS = List.of(
          Maintenance.class,
          DatabaseExport.class,
          DatabaseImport.class,
          ManageSearchEngine.class,
          ManageUsers.class,
          SetupAdministrator.class,
          SetupApplication.class,
          SetupDatabase.class,
          SetupExpert.class,
          SetupLocalization.class,
          SetupMail.class,
          SetupMoblog.class,
          SetupPermissions.class,
          SetupProxy.class,
          SetupTheme.class
  );

  // everything else changes something and requires a POST
  private final static List<String> READ_ONLY_PARAMETERS = Arrays.asList(new String[]{
          "step", "select", "prefix", "key", "edit", "login", "start", "show", "expert"
  });

  private final Map<String, SetupHandler> handlers = new HashMap<>();
  private final AutowireCapableBeanFactory components;
  private final ObjectProvider<ApplicationManager> applications;
  private final ObjectProvider<SnipSpace> space;

  /** Runs before the installation, when there are no components yet. */
  public ConfigureServlet(AutowireCapableBeanFactory components, ObjectProvider<ApplicationManager> applications,
                          ObjectProvider<SnipSpace> space) {
    this.components = components;
    this.applications = applications;
    this.space = space;
  }

  public void init() throws ServletException {
    super.init();
    for (Class<? extends SetupHandler> type : HANDLERS) {
      SetupHandler handler = components.createBean(type);
      handlers.put(handler.getName(), handler);
    }
  }

  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    doGet(request, response);
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws ServletException, IOException {

    // If this is not a multipart/form-data request continue
    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      try {
        request = new MultipartWrapper(request, "UTF-8");
      } catch (IllegalArgumentException e) {
        LOG.warn("multipart/form-data wrapper: {}", e.getMessage());
      }
    }

    if (!"POST".equals(request.getMethod()) && !READ_ONLY_PARAMETERS.containsAll(request.getParameterMap().keySet())) {
      RequestGuard.isPost(request, response);
      return;
    }

    HttpSession session = request.getSession();
    Configuration config = (Configuration) session.getAttribute(ATT_CONFIG);

    String prefix = request.getParameter(ATT_PREFIX);
    if (null == prefix) {
      prefix = (String) request.getAttribute(Configuration.APP_PREFIX);
    }
    if (prefix != null && config != null && !prefix.equals(config.getPrefix())) {
      session.removeAttribute(ATT_CONFIG);
      config = null;
    }

    ApplicationManager appManager;
    String appOid;
    if (config == null && ConfigurationProxy.getInstance().isInstalled()) {
      appManager = applications.getObject();
      appOid = appManager.getApplication(prefix != null && !"".equals(prefix) ? prefix : "/");
      Configuration existingConfig = ConfigurationManager.getInstance().getConfiguration(appOid);
      session.removeAttribute(ATT_USER);
      session.removeAttribute(ATT_STEP);
      session.removeAttribute(ATT_STEPS);
      if (existingConfig != null) {
        // make a copy and work on it as long as we are changing
        config = ConfigurationProxy.newInstance(existingConfig);
      }
    }

    if (null == config) {
      config = ConfigurationProxy.newInstance();
      if (prefix != null && !"".equals(prefix)) {
        if (!prefix.startsWith("/")) {
          prefix = "/" + prefix;
        }
        config.setPrefix(prefix);
      }
    }

    request.setAttribute(ATT_PREFIX, prefix);

    // TODO same as in InitFilter
    Application app = Application.get();
    String xForwardedHost = request.getHeader("X-Forwarded-Host");
    if (xForwardedHost != null) {
      String protocol = config.get(Configuration.APP_REAL_PROTOCOL, "http");
      String contextPath = config.get(Configuration.APP_REAL_PATH, "");

      int colonIndex = xForwardedHost.indexOf(':');
      String host = xForwardedHost;
      if (colonIndex != -1) {
        host = host.substring(0, colonIndex);
        int port = Integer.parseInt(xForwardedHost.substring(colonIndex + 1));
        app.storeObject(Application.URL, new URL(protocol, host, port, contextPath));
      } else {
        app.storeObject(Application.URL, new URL(protocol, host, contextPath));
      }
    } else {
      String protocol = new URL(request.getRequestURL().toString()).getProtocol();
      String host = request.getServerName();
      int port = request.getServerPort();
      String contextPath = request.getContextPath() + ("/".equals(prefix) ? "" : prefix);

      app.storeObject(Application.URL, new URL(protocol, host, port, contextPath));
    }

    Application.get().setConfiguration(config);
    session.setAttribute(ATT_CONFIG, config);

//    if (config.allow(Configuration.APP_PERM_REGISTER) &&
//      config.allow(Configuration.APP_PERM_WEBLOGSPING)) {
//      session.setAttribute(ATT_USAGE, "public");
//    } else if (!config.allow(Configuration.APP_PERM_REGISTER) &&
//      !config.allow(Configuration.APP_PERM_WEBLOGSPING)) {
//      session.setAttribute(ATT_USAGE, "closed");
//    } else if (!config.allow(Configuration.APP_PERM_WEBLOGSPING)) {
//      session.setAttribute(ATT_USAGE, "intranet");
//    } else {
//      session.setAttribute(ATT_USAGE, "custom");
//    }

    User user = Application.get().getUser();
    if (!config.isInstalled() || !config.isConfigured() || user.isAdmin()) {
      @SuppressWarnings("unchecked")
      List<String> steps = (List<String>) session.getAttribute(ATT_STEPS);
      if (steps == null) {
        if (config.isConfigured() && null != user && user.isAdmin()) {
          steps = new ArrayList<>(BASIC_STEPS);
          steps.addAll(EXPERT_STEPS);
          steps.addAll(CONFIG_STEPS);
          steps.remove(STEP_FINISH);
          steps.remove(STEP_ADMINISTRATOR);
          session.setAttribute(ATT_ADVANCED, "true");
          session.setAttribute(ATT_DEFAULTS, "true");
          session.setAttribute(ATT_USER, user);
        } else {
          String installKey = (String) session.getAttribute(Configuration.APP_INSTALL_KEY);
          if (null == installKey) {
            installKey = request.getParameter("key");
            if (null == installKey || !Digest.equal(config.getInstallKey(), installKey)) {
              request.setAttribute("steps", LOGIN_STEPS);
              request.setAttribute("step", "login");
              RequestDispatcher dispatcher = request.getRequestDispatcher("/admin/configure.jsp");
              dispatcher.forward(request, response);
              session.removeAttribute(ATT_CONFIG);
              return;
            }
            session.setAttribute(Configuration.APP_INSTALL_KEY, installKey);
          }

          steps = new ArrayList<>(BASIC_STEPS);
          if (!config.isInstalled()) {
            steps.add(0, STEP_DATABASE);
          }

          session.setAttribute(ATT_USAGE, "public");
        }
      }

      if (session.getAttribute(ATT_DEFAULTS) == null) {
        Locale locale = request.getLocale();
        if (null != locale.getCountry() && !"".equals(locale.getCountry())) {
          config.set(Configuration.APP_COUNTRY, locale.getCountry());
        }
        if (null != locale.getLanguage() && !"".equals(locale.getLanguage())) {
          config.set(Configuration.APP_LANGUAGE, locale.getLanguage());
        }
        // divide offset (ms) by an hour
        int offset = TimeZone.getDefault().getRawOffset() / (60 * 60 * 1000);
        String id = "GMT" + (offset >= 0 ? "+" : "") + offset;
        config.set(Configuration.APP_TIMEZONE, TimeZone.getTimeZone(id).getID());
        session.setAttribute(ATT_DEFAULTS, "true");
      }

      String step = request.getParameter("step");
      if (null == step || "".equals(step)) {
        step = request.getParameter("select");
        if (null == step || "".equals(step)) {
          step = steps.get(0);
        }
      } else {
        Map<String, String> errors = checkStep(step, request, response, config);
        if (null == errors) {
          return;
        } else if (errors.size() == 0) {
          if (request.getParameter("finish") != null) {
//            TODO: What was that for?
//            Map params = request.getParameterMap();
//            Iterator<String> iterator = params.keySet().iterator();
//            Map paramMap = new HashMap();
//            while (iterator.hasNext()) {
//              String key = iterator.next();
//              String[] values = (String[]) params.get(key);
//              paramMap.put(key, values[0]);
//            }

            try {
              InitializeDatabase.init(config);
              response.sendRedirect(config.getUrl());
              return;
            } catch (Exception e) {
              // restore config just to be sure
              errors.put("fatal", e.getMessage());
              LOG.error("unable to create the instance", e);
            }
          } else {
            if (request.getParameter("next") != null) {
              int idx = steps.indexOf(step);
              // if we see a "next" and this is the end it must be expert settings
              if (null != request.getParameter(ATT_ADVANCED)) {
                session.setAttribute(ATT_ADVANCED, "true");
                if (request.getParameter("advanced.all") != null) {
                  steps = addSteps(steps, EXPERT_STEPS);
                } else {
                  List<String> list = new ArrayList<>();
                  for (String advStep : request.getParameterMap().keySet()) {
                    if (advStep.startsWith("advanced.step.")) {
                      advStep = advStep.substring("advanced.step.".length());
                      list.add(advStep);
                    }
                  }
                  addSteps(steps, list);
                }
                step = steps.get(idx);
              } else {
                step = steps.get(idx + 1);
              }
            } else if (request.getParameter("previous") != null) {
              int idx = steps.indexOf(step);
              step = steps.get(idx - 1);
            } else if (request.getParameter("save") != null) {
              SnipSpace space = this.space.getObject();
              ByteArrayOutputStream configStream = new ByteArrayOutputStream();
              config.store(configStream);
              Snip configSnip = space.load(Configuration.SNIPSNAP_CONFIG);
              configSnip.setContent(configStream.toString("UTF-8"));
              space.store(configSnip);

              FileOutputStream globalsOs = new FileOutputStream(new File(config.getWebInfDir(), "application.conf"));
              config.storeGlobals(globalsOs);
              globalsOs.flush();
              globalsOs.close();
            }
          }
        } else {
          request.setAttribute(ATT_ERRORS, errors);
        }
      }

      if (!request.getContextPath().equals(config.getPath())) {
        config.setPath(request.getContextPath());
      }

      session.setAttribute(ATT_STEP, step);
      session.setAttribute(ATT_STEPS, steps);
      RequestDispatcher dispatcher = request.getRequestDispatcher("/admin/configure.jsp");
      dispatcher.forward(request, response);
      if (config.isConfigured()) {
        session.removeAttribute(ATT_CONFIG);
      }
      return;
    }
    session.removeAttribute(ATT_CONFIG);
    response.sendRedirect(config.getUrl());
  }


  private Map<String, String> checkStep(String step,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        Configuration config) {
    Map<String, String> errors = new HashMap<>();

    if (handlers.containsKey(step)) {
      SetupHandler handler = handlers.get(step);
      return handler.setup(request, response, config, errors);
    } else {
      LOG.debug("unknown step: {}", step);
    }

    return errors;
  }

  private List<String> addSteps(List<String> steps, List<String> toAdd) {
    steps.remove(STEP_FINISH);
    for (String step : toAdd) {
      if (!steps.contains(step)) {
        steps.add(step);
      }
    }
    steps.add(STEP_FINISH);
    return steps;
  }
}
