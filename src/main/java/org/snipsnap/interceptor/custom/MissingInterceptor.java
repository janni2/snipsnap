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
import org.snipsnap.util.ApplicationAwareMap;
import org.snipsnap.api.snip.Snip;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers which snips exist, as every link on every page asks for it.
 *
 * @author Stephan J. Schmidt
 */
public class MissingInterceptor implements MethodInterceptor {
  // snip name in upper case -> Boolean
  private final ApplicationAwareMap known = new ApplicationAwareMap(HashMap.class, ConcurrentHashMap.class);

  public Object invoke(MethodInvocation invocation) throws Throwable {
    String method = invocation.getMethod().getName();
    if ("exists".equals(method)) {
      Map existing = known.getMap();
      String key = key((String) invocation.getArguments()[0]);
      Object result = existing.get(key);
      if (null == result) {
        result = invocation.proceed();
        existing.put(key, result);
      }
      return result;
    }

    Object result = invocation.proceed();
    if ("create".equals(method)) {
      known.getMap().remove(key((String) invocation.getArguments()[0]));
    } else if ("remove".equals(method)) {
      known.getMap().remove(key(((Snip) invocation.getArguments()[0]).getName()));
    }
    return result;
  }

  private static String key(String name) {
    return name.toUpperCase();
  }
}
