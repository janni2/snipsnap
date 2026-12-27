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

package org.snipsnap.container;

import org.radeox.util.Service;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.storage.ApplicationStorage;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.storage.VersionStorage;
import org.snipsnap.app.ApplicationManager;
import org.snipsnap.app.JDBCApplicationStorage;
import org.snipsnap.app.PropertyFileApplicationStorage;
import org.snipsnap.components.IndexerService;
import org.snipsnap.components.LuceneIndexerService;
import org.snipsnap.components.SearchService;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.InitializeDatabase;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.interceptor.custom.MissingInterceptor;
import org.snipsnap.interceptor.custom.SnipSpaceACLInterceptor;
import org.snipsnap.jdbc.ConnectionManager;
import org.snipsnap.notification.MessageService;
import org.snipsnap.render.PlainTextRenderEngine;
import org.snipsnap.render.SnipRenderEngine;
import org.snipsnap.security.DefaultAccessController;
import org.snipsnap.snip.HomePage;
import org.snipsnap.snip.SnipSpaceImpl;
import org.snipsnap.snip.XMLSnipExport;
import org.snipsnap.snip.XMLSnipImport;
import org.snipsnap.snip.attachment.storage.FileAttachmentStorage;
import org.snipsnap.snip.label.LabelManager;
import org.snipsnap.snip.storage.JDBCSnipStorage;
import org.snipsnap.snip.storage.JDBCUserStorage;
import org.snipsnap.snip.storage.PropertyFileSnipStorage;
import org.snipsnap.snip.storage.PropertyFileUserStorage;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.DefaultAuthenticationService;
import org.snipsnap.user.DefaultPermissionManager;
import org.snipsnap.user.DefaultUserManager;
import org.snipsnap.user.LoginThrottle;
import org.snipsnap.user.PasswordService;
import org.snipsnap.util.mail.PostDaemon;
import org.snipsnap.versioning.DefaultVersionManager;
import org.snipsnap.versioning.DifferenceService;
import org.snipsnap.versioning.JDBCVersionStorage;
import org.snipsnap.versioning.VersionManager;
import org.snipsnap.versioning.cookbook.CookbookDifferenceService;
import org.snipsnap.xmlrpc.BloggerHandler;
import org.snipsnap.xmlrpc.GeneratorHandler;
import org.snipsnap.xmlrpc.MetaWeblogHandler;
import org.snipsnap.xmlrpc.SnipSnapHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.type.AnnotationMetadata;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

/**
 * The components SnipSnap consists of. They are created when they are needed, because
 * the storage is chosen during the installation, when the web server is already running.
 */
@Lazy
@Configuration(proxyBeanMethods = false)
@Import(ComponentConfiguration.Registrar.class)
public class ComponentConfiguration {
  private static final List<Class<?>> COMPONENTS = List.of(
    DefaultPermissionManager.class, DefaultAccessController.class, DefaultUserManager.class,
    LoginThrottle.class, DefaultAuthenticationService.class, PasswordService.class, DefaultSessionService.class,
    FileAttachmentStorage.class, PlainTextRenderEngine.class, LuceneIndexerService.class,
    SearchService.class, BloggerHandler.class, MetaWeblogHandler.class,
    GeneratorHandler.class, SnipSnapHandler.class, MessageService.class,
    ApplicationManager.class, LabelManager.class, CookbookDifferenceService.class,
    PostDaemon.class, HomePage.class, XMLSnipImport.class, XMLSnipExport.class, InitializeDatabase.class);

  @Bean(Components.DEFAULT_ENGINE)
  SnipRenderEngine snipRenderEngine(AuthenticationService authenticationService, SnipSpace space) {
    return new SnipRenderEngine(authenticationService, space);
  }

  @Bean
  SnipSpace snipSpace(SnipStorage storage, ApplicationManager applications,
                      VersionManager versions, IndexerService indexer, MessageService messages) {
    return (SnipSpace) Aspects.wrap(new SnipSpaceImpl(storage, applications, versions, indexer, messages),
                                    new MissingInterceptor(), new SnipSpaceACLInterceptor());
  }

  @Bean(destroyMethod = "") // closed by the ConnectionManager
  DataSource dataSource() {
    return ConnectionManager.getDataSource();
  }

  @Bean
  ApplicationStorage applicationStorage(ObjectProvider<DataSource> database) {
    return usesFiles() ? new PropertyFileApplicationStorage() : new JDBCApplicationStorage(database.getObject());
  }

  @Bean
  UserStorage userStorage(ObjectProvider<DataSource> database) {
    return usesFiles() ? new PropertyFileUserStorage() : new JDBCUserStorage(database.getObject());
  }

  @Bean
  SnipStorage snipStorage(ObjectProvider<DataSource> database) {
    return usesFiles() ? new PropertyFileSnipStorage() : new JDBCSnipStorage(database.getObject());
  }

  /** The files of a snip contain its versions, a database has a table for them. */
  @Bean
  VersionManager versionManager(SnipStorage snips, ObjectProvider<DataSource> database, DifferenceService differences) {
    VersionStorage versions = usesFiles() ? (VersionStorage) snips : new JDBCVersionStorage(database.getObject());
    return new DefaultVersionManager(versions, differences);
  }

  private static boolean usesFiles() {
    if (!ConfigurationProxy.getInstance().isInstalled()) {
      throw new IllegalStateException("the storage is not known before the installation");
    }
    return "file".equals(ConfigurationProxy.getInstance().getDatabase());
  }

  /** Adds the components whose constructors say everything, and those of plugins. */
  static class Registrar implements ImportBeanDefinitionRegistrar {
    @Override
    public void registerBeanDefinitions(AnnotationMetadata metadata, BeanDefinitionRegistry registry) {
      List<Class<?>> types = new ArrayList<>(COMPONENTS);
      types.addAll(Service.providerClasses(Component.class));
      for (Class<?> type : types) {
        BeanDefinition definition = BeanDefinitionBuilder.genericBeanDefinition(type).setLazyInit(true).getBeanDefinition();
        registry.registerBeanDefinition(type.getName(), definition);
      }
    }
  }
}
