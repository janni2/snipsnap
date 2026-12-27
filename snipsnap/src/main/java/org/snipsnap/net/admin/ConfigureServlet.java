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
import org.snipsnap.net.filter.RequestAddress;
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

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.*;
import java.util.*;

/**
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class ConfigureServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(ConfigureServlet.class);

  /** How open the wiki is, preselected in the step "application". */
  final static String ATT_USAGE = "usage";

  private final static String ATT_PREFIX = "prefix";
  private final static String ATT_CONFIG = "newconfig";
  private final static String ATT_ADVANCED = "advanced";
  private final static String ATT_DEFAULTS = "defaults";
  private final static String ATT_STEPS = "steps";
  private final static String ATT_STEP = "step";
  private final static String ATT_ERRORS = "errors";
  private final static String ATT_USER = "configuser";

  private final static String PAGE = "/admin/configure.jsp";
  private final static String ADVANCED_STEP = "advanced.step.";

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
  private final static Set<String> READ_ONLY_PARAMETERS =
    Set.of("step", "select", "prefix", "key", "edit", "login", "start", "show", "expert");

  private final Map<String, SetupHandler> handlers = new HashMap<>();
  private final AutowireCapableBeanFactory components;
  private final ObjectProvider<ApplicationManager> applications;
  private final ObjectProvider<SnipSpace> space;
  private final ObjectProvider<InitializeDatabase> initializeDatabase;

  /** Runs before the installation, when there are no components yet. */
  public ConfigureServlet(AutowireCapableBeanFactory components, ObjectProvider<ApplicationManager> applications,
                          ObjectProvider<SnipSpace> space, ObjectProvider<InitializeDatabase> initializeDatabase) {
    this.components = components;
    this.applications = applications;
    this.space = space;
    this.initializeDatabase = initializeDatabase;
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
    request = unwrapMultipart(request);
    if (!"POST".equals(request.getMethod()) && !READ_ONLY_PARAMETERS.containsAll(request.getParameterMap().keySet())) {
      RequestGuard.isPost(request, response);
      return;
    }

    HttpSession session = request.getSession();
    String prefix = getPrefix(request);
    Configuration config = getConfiguration(session, prefix);
    request.setAttribute(ATT_PREFIX, prefix);
    session.setAttribute(ATT_CONFIG, config);

    Application app = Application.get();
    app.storeObject(Application.URL, RequestAddress.of(request, config, config.getPrefix()));
    app.setConfiguration(config);

    User user = app.getUser();
    if (config.isInstalled() && config.isConfigured() && !user.isAdmin()) {
      session.removeAttribute(ATT_CONFIG);
      response.sendRedirect(config.getUrl());
      return;
    }

    @SuppressWarnings("unchecked")
    List<String> steps = (List<String>) session.getAttribute(ATT_STEPS);
    if (steps == null) {
      if (config.isConfigured() && null != user && user.isAdmin()) {
        steps = SetupSteps.forAdministrator();
        session.setAttribute(ATT_ADVANCED, "true");
        session.setAttribute(ATT_DEFAULTS, "true");
        session.setAttribute(ATT_USER, user);
      } else if (hasInstallKey(request, config)) {
        steps = SetupSteps.forInstallation(!config.isInstalled());
        session.setAttribute(ATT_USAGE, "public");
      } else {
        request.setAttribute(ATT_STEPS, SetupSteps.LOGIN);
        request.setAttribute(ATT_STEP, "login");
        request.getRequestDispatcher(PAGE).forward(request, response);
        session.removeAttribute(ATT_CONFIG);
        return;
      }
    }

    if (session.getAttribute(ATT_DEFAULTS) == null) {
      setDefaults(config, request.getLocale());
      session.setAttribute(ATT_DEFAULTS, "true");
    }

    String step = request.getParameter("step");
    if (isEmpty(step)) {
      String selected = request.getParameter("select");
      step = isEmpty(selected) ? steps.get(0) : selected;
    } else {
      step = submit(step, steps, request, response, config);
      if (null == step) {
        return;
      }
    }

    if (!request.getContextPath().equals(config.getPath())) {
      config.setPath(request.getContextPath());
    }

    session.setAttribute(ATT_STEP, step);
    session.setAttribute(ATT_STEPS, steps);
    request.getRequestDispatcher(PAGE).forward(request, response);
    if (config.isConfigured()) {
      session.removeAttribute(ATT_CONFIG);
    }
  }

  private static HttpServletRequest unwrapMultipart(HttpServletRequest request) throws IOException {
    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      try {
        return new MultipartWrapper(request, "UTF-8");
      } catch (IllegalArgumentException e) {
        LOG.warn("multipart/form-data wrapper: {}", e.getMessage());
      }
    }
    return request;
  }

  /** The prefix of the wiki to set up, null if the request does not name one. */
  private static String getPrefix(HttpServletRequest request) {
    String prefix = request.getParameter(ATT_PREFIX);
    if (null == prefix) {
      prefix = (String) request.getAttribute(Configuration.APP_PREFIX);
    }
    if (isEmpty(prefix)) {
      return null;
    }
    return prefix.startsWith("/") ? prefix : "/" + prefix;
  }

  /** The configuration is a copy as long as it is changed. It is kept in the session until it is complete. */
  private Configuration getConfiguration(HttpSession session, String prefix) {
    Configuration config = (Configuration) session.getAttribute(ATT_CONFIG);
    if (config != null && (null == prefix || prefix.equals(config.getPrefix()))) {
      return config;
    }

    if (ConfigurationProxy.getInstance().isInstalled()) {
      session.removeAttribute(ATT_USER);
      session.removeAttribute(ATT_STEP);
      session.removeAttribute(ATT_STEPS);
      String appOid = applications.getObject().getApplication(null == prefix ? "/" : prefix);
      Configuration existing = ConfigurationManager.getInstance().getConfiguration(appOid);
      if (existing != null) {
        return ConfigurationProxy.newInstance(existing);
      }
    }

    config = ConfigurationProxy.newInstance();
    if (prefix != null) {
      config.setPrefix(prefix);
    }
    return config;
  }

  private static boolean hasInstallKey(HttpServletRequest request, Configuration config) {
    HttpSession session = request.getSession();
    if (session.getAttribute(Configuration.APP_INSTALL_KEY) != null) {
      return true;
    }
    String key = request.getParameter("key");
    if (null == key || !Digest.equal(config.getInstallKey(), key)) {
      return false;
    }
    session.setAttribute(Configuration.APP_INSTALL_KEY, key);
    return true;
  }

  private static void setDefaults(Configuration config, Locale locale) {
    if (!isEmpty(locale.getCountry())) {
      config.set(Configuration.APP_COUNTRY, locale.getCountry());
    }
    if (!isEmpty(locale.getLanguage())) {
      config.set(Configuration.APP_LANGUAGE, locale.getLanguage());
    }
    // divide offset (ms) by an hour
    int offset = TimeZone.getDefault().getRawOffset() / (60 * 60 * 1000);
    String id = "GMT" + (offset >= 0 ? "+" : "") + offset;
    config.set(Configuration.APP_TIMEZONE, TimeZone.getTimeZone(id).getID());
  }

  /**
   * Take over what was entered.
   *
   * @return the step to show next, null if the request is answered already
   */
  private String submit(String step, List<String> steps, HttpServletRequest request, HttpServletResponse response,
                        Configuration config) throws IOException {
    Map<String, String> errors = new HashMap<>();
    SetupHandler handler = handlers.get(step);
    if (handler != null) {
      errors = handler.setup(request, response, config, errors);
      if (null == errors) {
        return null;
      }
    }
    if (!errors.isEmpty()) {
      request.setAttribute(ATT_ERRORS, errors);
      return step;
    }

    if (request.getParameter("finish") != null) {
      try {
        initializeDatabase.getObject().init(config);
        response.sendRedirect(config.getUrl());
        return null;
      } catch (Exception e) {
        LOG.error("unable to create the instance", e);
        errors.put("fatal", e.getMessage());
        return step;
      }
    }
    if (request.getParameter("next") != null) {
      return request.getParameter(ATT_ADVANCED) == null
        ? SetupSteps.next(steps, step) : addAdvancedSteps(steps, step, request);
    }
    if (request.getParameter("previous") != null) {
      return SetupSteps.previous(steps, step);
    }
    if (request.getParameter("save") != null) {
      save(config);
    }
    return step;
  }

  private static String addAdvancedSteps(List<String> steps, String step, HttpServletRequest request) {
    request.getSession().setAttribute(ATT_ADVANCED, "true");
    if (request.getParameter("advanced.all") != null) {
      return SetupSteps.addExpert(steps, step);
    }
    List<String> chosen = request.getParameterMap().keySet().stream()
      .filter(name -> name.startsWith(ADVANCED_STEP))
      .map(name -> name.substring(ADVANCED_STEP.length()))
      .toList();
    return SetupSteps.add(steps, chosen, step);
  }

  private void save(Configuration config) throws IOException {
    SnipSpace space = this.space.getObject();
    ByteArrayOutputStream content = new ByteArrayOutputStream();
    config.store(content);
    Snip snip = space.load(Configuration.SNIPSNAP_CONFIG);
    snip.setContent(content.toString("UTF-8"));
    space.store(snip);

    try (OutputStream globals = new FileOutputStream(new File(config.getWebInfDir(), "application.conf"))) {
      config.storeGlobals(globals);
    }
  }

  private static boolean isEmpty(String value) {
    return null == value || value.isEmpty();
  }
}
