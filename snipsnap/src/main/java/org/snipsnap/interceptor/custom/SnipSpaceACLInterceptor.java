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

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.snipsnap.user.Roles;
import org.snipsnap.user.Security;
import org.snipsnap.api.app.Application;

import java.security.GeneralSecurityException;

/**
 * Only administrators may remove snips.
 */
public class SnipSpaceACLInterceptor implements MethodInterceptor {
  private final Roles roles = new Roles(Roles.ADMIN);

  public Object invoke(MethodInvocation invocation) throws Throwable {
    if ("remove".equals(invocation.getMethod().getName())
        && !Security.hasRoles(Application.get().getUser(), null, roles)) {
      throw new GeneralSecurityException("Not allowed to remove.");
    }
    return invocation.proceed();
  }
}
