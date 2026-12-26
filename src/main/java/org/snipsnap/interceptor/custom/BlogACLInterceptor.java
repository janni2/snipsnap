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

package org.snipsnap.interceptor.custom;

import org.snipsnap.security.acl.Permission;
import org.snipsnap.security.acl.OwnerAccessContext;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.snipsnap.security.AccessController;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;

import java.security.GeneralSecurityException;

/**
 * Checks if the current user may post to a weblog.
 */
public class BlogACLInterceptor implements MethodInterceptor {
  private final AccessController access =
    (AccessController) Components.getComponent(AccessController.class);

  public Object invoke(MethodInvocation invocation) throws Throwable {
    if (invocation.getMethod().getName().startsWith("post")
        && !access.checkPermission(Application.get().getUser(), new Permission("POST_BLOG"), new OwnerAccessContext(null))) {
      throw new GeneralSecurityException("Not allowed to post.");
    }
    return invocation.proceed();
  }
}
