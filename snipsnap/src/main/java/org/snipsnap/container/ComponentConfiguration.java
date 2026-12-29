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

import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.net.Pages;
import org.snipsnap.net.Templates;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.storage.VersionStorage;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.components.IndexerService;
import org.snipsnap.components.LuceneIndexerService;
import org.snipsnap.components.SearchService;
import org.snipsnap.config.ConfigurationProxy;
import org.snipsnap.config.InitializeDatabase;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.interceptor.custom.MissingInterceptor;
import org.snipsnap.interceptor.custom.SnipSpaceACLInterceptor;
import org.snipsnap.jdbc.ConnectionManager;
import org.snipsnap.render.PlainTextRenderEngine;
import org.snipsnap.render.SnipRenderEngine;
import org.snipsnap.snip.HomePage;
import org.snipsnap.snip.SnipSpaceImpl;
import org.snipsnap.snip.XMLSnipExport;
import org.snipsnap.snip.XMLSnipImport;
import org.snipsnap.snip.attachment.storage.FileAttachmentStorage;
import org.snipsnap.snip.ReferrerBlacklist;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.CurrentUsers;
import org.snipsnap.snip.storage.FileAccessKeyStorage;
import org.snipsnap.snip.storage.FileProposalStorage;
import org.snipsnap.snip.storage.JDBCAccessKeyStorage;
import org.snipsnap.snip.storage.JDBCProposalStorage;
import org.snipsnap.snip.storage.JDBCSnipStorage;
import org.snipsnap.snip.storage.JDBCUserStorage;
import org.snipsnap.snip.storage.FileSnipStorage;
import org.snipsnap.snip.storage.FileUserStorage;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.DefaultAuthenticationService;
import org.snipsnap.user.DefaultUserManager;
import org.snipsnap.user.LoginThrottle;
import org.snipsnap.user.PasswordService;
import org.snipsnap.util.mail.Mail;
import org.snipsnap.util.mail.PostDaemon;
import org.snipsnap.versioning.DefaultVersionManager;
import org.snipsnap.versioning.JDBCVersionStorage;
import org.snipsnap.versioning.VersionManager;
import org.snipsnap.security.AccessKeyStorage;
import org.snipsnap.proposal.ProposalStorage;
import org.snipsnap.proposal.Proposals;
import org.snipsnap.security.AccessKeys;
import org.snipsnap.security.Logins;
import org.snipsnap.security.ProgramLogin;
import org.snipsnap.security.Visitors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.type.AnnotationMetadata;

import javax.sql.DataSource;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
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
    DefaultUserManager.class,
    LoginThrottle.class, DefaultAuthenticationService.class, PasswordService.class, Logins.class, Visitors.class,
    AccessKeys.class, ProgramLogin.class, Proposals.class,
    FileAttachmentStorage.class, PlainTextRenderEngine.class, LuceneIndexerService.class,
    SearchService.class, ConfigurationManager.class, CurrentUsers.class, ReferrerBlacklist.class,
    PostDaemon.class, Mail.class, Pages.class, Templates.class, HomePage.class, XMLSnipImport.class, XMLSnipExport.class, InitializeDatabase.class);

  /**
   * The settings of the wiki. Every call goes to those of the current request, because they are
   * replaced by the installation, and whoever changes them works with a copy.
   */
  @Bean
  static org.snipsnap.api.config.Configuration settings() {
    return (org.snipsnap.api.config.Configuration) Proxy.newProxyInstance(ComponentConfiguration.class.getClassLoader(),
      new Class<?>[]{org.snipsnap.api.config.Configuration.class}, (proxy, method, arguments) -> {
        try {
          return method.invoke(Application.get().getConfiguration(), arguments);
        } catch (InvocationTargetException e) {
          throw e.getCause();
        }
      });
  }

  @Bean(Components.DEFAULT_ENGINE)
  SnipRenderEngine snipRenderEngine(AuthenticationService authenticationService, SnipSpace space,
                                    org.snipsnap.api.config.Configuration settings) {
    return new SnipRenderEngine(authenticationService, space, settings);
  }

  @Bean
  SnipSpace snipSpace(SnipStorage storage, VersionManager versions, IndexerService indexer, ApplicationEventPublisher events,
                     AttachmentStorage attachments, org.snipsnap.api.config.Configuration settings) {
    return (SnipSpace) Aspects.wrap(new SnipSpaceImpl(storage, versions, indexer, events, attachments, settings),
                                    new MissingInterceptor(), new SnipSpaceACLInterceptor());
  }

  @Bean(destroyMethod = "") // closed by the ConnectionManager
  DataSource dataSource() {
    return ConnectionManager.getDataSource();
  }

  @Bean
  UserStorage userStorage(ObjectProvider<DataSource> database, org.snipsnap.api.config.Configuration settings) {
    return usesFiles() ? new FileUserStorage(settings) : new JDBCUserStorage(database.getObject());
  }

  @Bean
  AccessKeyStorage accessKeyStorage(ObjectProvider<DataSource> database, org.snipsnap.api.config.Configuration settings) {
    return usesFiles() ? new FileAccessKeyStorage(settings) : new JDBCAccessKeyStorage(database.getObject());
  }

  @Bean
  ProposalStorage proposalStorage(ObjectProvider<DataSource> database, org.snipsnap.api.config.Configuration settings) {
    return usesFiles() ? new FileProposalStorage(settings) : new JDBCProposalStorage(database.getObject());
  }

  @Bean
  SnipStorage snipStorage(ObjectProvider<DataSource> database, org.snipsnap.api.config.Configuration settings) {
    return usesFiles() ? new FileSnipStorage(settings) : new JDBCSnipStorage(database.getObject());
  }

  /** The files of a snip contain its versions, a database has a table for them. */
  @Bean
  VersionManager versionManager(SnipStorage snips, ObjectProvider<DataSource> database) {
    VersionStorage versions = usesFiles() ? (VersionStorage) snips : new JDBCVersionStorage(database.getObject());
    return new DefaultVersionManager(versions);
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
      for (Class<?> type : COMPONENTS) {
        BeanDefinition definition = BeanDefinitionBuilder.genericBeanDefinition(type).setLazyInit(true).getBeanDefinition();
        registry.registerBeanDefinition(type.getName(), definition);
      }
    }
  }
}
