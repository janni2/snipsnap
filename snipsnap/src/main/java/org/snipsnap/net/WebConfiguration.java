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

package org.snipsnap.net;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.http.HttpServlet;
import org.snipsnap.jdbc.ConnectionManager;
import org.snipsnap.net.admin.ConfigureServlet;
import org.snipsnap.net.filter.InitFilter;
import org.snipsnap.net.filter.RequestGuard;
import org.snipsnap.user.SessionListener;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.io.File;

/**
 * Registers servlets and filters, this replaces web.xml.
 */
@Configuration(proxyBeanMethods = false)
public class WebConfiguration {
  /**
   * @param home       the directory for configuration and content
   * @param installKey required to set up SnipSnap, a random one is created if it is empty
   */
  @Bean
  public ServletContextInitializer web(@Value("${snipsnap.home}") File home,
                                       @Value("${snipsnap.install-key}") String installKey,
                                       @Value("${server.port}") String port) {
    return context -> {
      context.setRequestCharacterEncoding("UTF-8");
      context.setResponseCharacterEncoding("UTF-8");
      context.addListener(new SessionListener());
      context.addListener(new BeanProperties());
      add(context, new RequestGuard());
      add(context, new InitFilter(home.getAbsoluteFile(), installKey, port));
      addServlets(context);
    };
  }

  private static void addServlets(ServletContext context) {
    add(context, Layouter.class, "/exec/*");
    add(context, PluginServlet.class, "/plugin/*");
    add(context, CssHandlerServlet.class, "/theme/*");
    add(context, ThemeImageServlet.class, "/theme/images/*");
    add(context, FileUploadServlet.class, "/exec/upload");
    add(context, FileDownloadServlet.class);
    add(context, StoreLabelServlet.class, "/exec/storelabel");
    add(context, LabelsServlet.class, "/exec/labels");
    add(context, SnipViewServlet.class, "/space/*");
    add(context, HistoryServlet.class, "/exec/history");
    add(context, SnipVersionServlet.class, "/exec/version");
    add(context, DiffServlet.class, "/exec/diff");
    add(context, RenderServlet.class, "/exec/render");
    add(context, NameSpaceServlet.class, "/exec/namespace");
    add(context, RdfServlet.class, "/rdf/*");
    add(context, SnipRawServlet.class, "/raw/*");
    add(context, VersionServlet.class, "/rest/version");
    add(context, RssServlet.class, "/exec/rss");
    add(context, RsdServlet.class, "/exec/rsd");
    add(context, XmlRpcServlet.class, "/RPC2");
    add(context, SnipCopyServlet.class, "/exec/copy");
    add(context, SnipEditServlet.class, "/exec/new", "/exec/edit");
    add(context, SnipLockServlet.class, "/exec/lock");
    add(context, SnipStoreServlet.class, "/exec/store");
    add(context, SnipRemoveServlet.class, "/exec/remove");
    add(context, PostStoreServlet.class, "/exec/storepost");
    add(context, CommentViewServlet.class, "/comments/*");
    add(context, CommentStoreServlet.class, "/exec/storecomment");
    add(context, ChangePasswordServlet.class, "/exec/changepass");
    add(context, MailPasswordKeyServlet.class, "/exec/mailkey");
    add(context, LoginServlet.class, "/exec/authenticate");
    add(context, NewUserServlet.class, "/exec/newuser");
    add(context, iCalServlet.class, "/exec/ical/*");
    add(context, RobotServlet.class, "/robots.txt");
    add(context, ConfigureServlet.class, "/admin/configure");
    add(context, org.snipsnap.net.admin.ThemeImageServlet.class, "/admin/themeimage");
  }

  private static void add(ServletContext context, Filter filter) {
    context.addFilter(filter.getClass().getName(), filter).addMappingForUrlPatterns(null, true, "/*");
  }

  /** The names of the servlets are used to dispatch requests. */
  private static void add(ServletContext context, Class<? extends HttpServlet> servlet, String... patterns) {
    ServletRegistration registration = context.addServlet(servlet.getName(), servlet);
    if (patterns.length > 0) {
      registration.addMapping(patterns);
    }
  }

  @Bean
  public WebServerFactoryCustomizer<TomcatServletWebServerFactory> pages() {
    return factory -> {
      factory.addErrorPages(new ErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, "/error.jsp"));
      factory.addContextCustomizers(context -> context.addWelcomeFile("index.jsp"));
      factory.addContextCustomizers(UnpackedWar::use);
    };
  }

  @Bean
  public DisposableBean closeDatabase() {
    return ConnectionManager::removeInstance;
  }
}
