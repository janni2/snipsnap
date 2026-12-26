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
import org.snipsnap.security.AccessController;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;

import java.security.GeneralSecurityException;

/**
 * Checks if the current user may change a snip and hides the configuration
 * from everybody except administrators.
 *
 * @author stephan
 */
public class ACLInterceptor implements MethodInterceptor {
  private final AccessController controller =
    (AccessController) Components.getComponent(AccessController.class);

  public Object invoke(MethodInvocation invocation) throws Throwable {
    // hack should a.) also check other methods b.) declare security for every method
    String name = invocation.getMethod().getName();
    boolean changes = name.startsWith("set");
    if (changes || "getContent".equals(name) || "getXMLContent".equals(name)) {
      User user = Application.get().getUser();
      Snip snip = (Snip) invocation.getThis();
      if (user != null && !user.isAdmin()) { // TODO: checking for the admin is a hack
        if (changes) {
          if (!controller.checkPermission(user, AccessController.EDIT_SNIP, snip)) {
            throw new GeneralSecurityException(snip.getName() + ": " + user + " is not allowed to modify object");
          }
        } else if ("SnipSnap/config".equals(snip.getName()) || snip.getName().startsWith("SnipSnap/blacklist")) {
          return "content protected";
        }
      }
    }
    return invocation.proceed();
  }
}
