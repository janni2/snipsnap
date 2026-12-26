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

import org.snipsnap.app.ApplicationManager;
import org.snipsnap.components.IndexerService;
import org.snipsnap.components.LuceneIndexerService;
import org.snipsnap.components.SearchService;
import org.snipsnap.feeder.BasicFeederRepository;
import org.snipsnap.feeder.FeederRepository;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.interceptor.custom.MissingInterceptor;
import org.snipsnap.interceptor.custom.SnipSpaceACLInterceptor;
import org.snipsnap.notification.MessageService;
import org.snipsnap.render.PlainTextRenderEngine;
import org.snipsnap.render.SnipRenderEngine;
import org.snipsnap.security.AccessController;
import org.snipsnap.security.DefaultAccessController;
import org.snipsnap.snip.SnipSpaceImpl;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.snip.attachment.storage.FileAttachmentStorage;
import org.snipsnap.snip.label.LabelManager;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.DefaultAuthenticationService;
import org.snipsnap.user.DefaultPermissionManager;
import org.snipsnap.user.DefaultUserManager;
import org.snipsnap.user.PasswordService;
import org.snipsnap.user.PermissionManager;
import org.snipsnap.user.UserManager;
import org.snipsnap.versioning.DefaultVersionManager;
import org.snipsnap.versioning.DifferenceService;
import org.snipsnap.versioning.VersionManager;
import org.snipsnap.versioning.cookbook.CookbookDifferenceService;
import org.snipsnap.xmlrpc.BloggerHandler;
import org.snipsnap.xmlrpc.GeneratorHandler;
import org.snipsnap.xmlrpc.MetaWeblogHandler;
import org.snipsnap.xmlrpc.SnipSnapHandler;
import org.snipsnap.xmlrpc.WeblogHandler;
import org.snipsnap.xmlrpc.WeblogsPingHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import snipsnap.api.container.Components;
import snipsnap.api.snip.SnipSpace;
import snipsnap.api.storage.SnipStorage;

/**
 * The components SnipSnap consists of. Needs one of the storages below.
 */
@Configuration(proxyBeanMethods = false)
@Import({
  DefaultPermissionManager.class, DefaultAccessController.class, DefaultUserManager.class,
  DefaultAuthenticationService.class, PasswordService.class, DefaultSessionService.class,
  FileAttachmentStorage.class, PlainTextRenderEngine.class, LuceneIndexerService.class,
  SearchService.class, BloggerHandler.class, MetaWeblogHandler.class, WeblogsPingHandler.class,
  GeneratorHandler.class, WeblogHandler.class, SnipSnapHandler.class, MessageService.class,
  ApplicationManager.class, LabelManager.class, BasicFeederRepository.class,
  DefaultVersionManager.class, CookbookDifferenceService.class
})
class ComponentConfiguration {

  @Bean(Components.DEFAULT_ENGINE)
  SnipRenderEngine snipRenderEngine(AuthenticationService authenticationService) {
    return new SnipRenderEngine(authenticationService);
  }

  @Bean
  SnipSpace snipSpace(SnipStorage storage, ApplicationManager applications,
                      VersionManager versions, IndexerService indexer) {
    return (SnipSpace) Aspects.wrap(new SnipSpaceImpl(storage, applications, versions, indexer),
                                    new MissingInterceptor(), new SnipSpaceACLInterceptor());
  }
}
