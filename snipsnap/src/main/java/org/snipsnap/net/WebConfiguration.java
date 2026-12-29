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
import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.http.HttpServlet;
import org.snipsnap.api.container.Components;
import org.snipsnap.jdbc.ConnectionManager;
import org.snipsnap.net.admin.ConfigureServlet;
import org.snipsnap.net.filter.InitFilter;
import org.snipsnap.net.filter.RequestGuard;
import org.snipsnap.net.filter.UserFilter;
import org.snipsnap.user.CurrentUsers;
import org.snipsnap.user.SessionListener;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

/**
 * Registers servlets and filters, this replaces web.xml.
 */
@Configuration(proxyBeanMethods = false)
public class WebConfiguration {
  @Bean
  public ServletContextInitializer web(ConfigurableListableBeanFactory components) {
    Components.setFactory(components);
    return context -> {
      context.setRequestCharacterEncoding("UTF-8");
      context.setResponseCharacterEncoding("UTF-8");
      context.addListener(new SessionListener(components.getBeanProvider(CurrentUsers.class)));
      addServlets((servlet, patterns) -> add(context, components, servlet, patterns));
    };
  }

  /** The filters run in this order, Spring Security adds its own between the second and the third. */
  @Bean
  FilterRegistrationBean<RequestGuard> requestGuard() {
    return register(new RequestGuard(), SecurityFilterProperties.DEFAULT_FILTER_ORDER - 2);
  }

  @Bean
  FilterRegistrationBean<InitFilter> initFilter(@Value("${snipsnap.home}") File home,
                                                @Value("${snipsnap.install-key}") String installKey,
                                                @Value("${server.port}") String port, BeanFactory components) {
    return register(new InitFilter(home.getAbsoluteFile(), installKey, port, components),
      SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1);
  }

  @Bean
  FilterRegistrationBean<UserFilter> userFilter(BeanFactory components) {
    return register(new UserFilter(components), SecurityFilterProperties.DEFAULT_FILTER_ORDER + 1);
  }

  private static <T extends Filter> FilterRegistrationBean<T> register(T filter, int order) {
    FilterRegistrationBean<T> registration = new FilterRegistrationBean<>(filter);
    registration.setOrder(order);
    return registration;
  }

  static void addServlets(Servlets servlets) {
    servlets.add(Layouter.class, "", "/exec/*");
    servlets.add(CssHandlerServlet.class, "/theme/*");
    servlets.add(ThemeImageServlet.class, "/theme/images/*");
    servlets.add(FileUploadServlet.class, "/exec/upload");
    servlets.add(FileDownloadServlet.class);
    servlets.add(StoreLabelServlet.class, "/exec/storelabel");
    servlets.add(LabelsServlet.class, "/exec/labels");
    servlets.add(SnipViewServlet.class, "/space/*");
    servlets.add(HistoryServlet.class, "/exec/history");
    servlets.add(SnipVersionServlet.class, "/exec/version");
    servlets.add(DiffServlet.class, "/exec/diff");
    servlets.add(RdfServlet.class, "/rdf/*");
    servlets.add(SnipRawServlet.class, "/raw/*");
    servlets.add(VersionServlet.class, "/rest/version");
    servlets.add(RssServlet.class, "/exec/rss");
    servlets.add(McpServlet.class, "/mcp");
    servlets.add(SnipCopyServlet.class, "/exec/copy");
    servlets.add(SnipEditServlet.class, "/exec/new", "/exec/edit");
    servlets.add(SnipLockServlet.class, "/exec/lock");
    servlets.add(SnipMarkServlet.class, "/exec/mark");
    servlets.add(ProposalsServlet.class, "/exec/proposals");
    servlets.add(SnipStoreServlet.class, "/exec/store");
    servlets.add(SnipRemoveServlet.class, "/exec/remove");
    servlets.add(PostStoreServlet.class, "/exec/storepost");
    servlets.add(CommentViewServlet.class, "/comments/*");
    servlets.add(CommentStoreServlet.class, "/exec/storecomment");
    servlets.add(ChangePasswordServlet.class, "/exec/changepass");
    servlets.add(MailPasswordKeyServlet.class, "/exec/mailkey");
    servlets.add(LoginServlet.class, "/exec/authenticate");
    servlets.add(KeysServlet.class, "/exec/keys");
    servlets.add(NewUserServlet.class, "/exec/newuser");
    servlets.add(iCalServlet.class, "/exec/ical/*");
    servlets.add(RobotServlet.class, "/robots.txt");
    servlets.add(ConfigureServlet.class, "/admin/configure");
    servlets.add(org.snipsnap.net.admin.ThemeImageServlet.class, "/admin/themeimage");
  }

  interface Servlets {
    void add(Class<? extends HttpServlet> servlet, String... patterns);
  }

  /** The names of the servlets are used to dispatch requests. */
  private static void add(ServletContext context, AutowireCapableBeanFactory components,
                          Class<? extends HttpServlet> servlet, String... patterns) {
    ServletRegistration.Dynamic registration = context.addServlet(servlet.getName(), new LazyServlet(servlet, components));
    // the files of a form are kept on the disk if they are not small
    registration.setMultipartConfig(new MultipartConfigElement(null, -1, -1, 100_000));
    if (patterns.length > 0) {
      registration.addMapping(patterns);
    }
  }

  @Bean
  public DisposableBean closeDatabase() {
    return ConnectionManager::removeInstance;
  }
}
