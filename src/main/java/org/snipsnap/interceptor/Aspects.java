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

package org.snipsnap.interceptor;

import org.aopalliance.intercept.MethodInterceptor;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.interceptor.custom.ACLInterceptor;
import org.snipsnap.interceptor.custom.BlogACLInterceptor;
import org.snipsnap.snip.BlogImpl;
import org.snipsnap.snip.SnipImpl;
import org.springframework.aop.framework.ProxyFactory;

/**
 * Wraps objects into proxies that check permissions before each call.
 */
public class Aspects {
  // created on first use, the interceptors need the components
  private static class Interceptors {
    private static final MethodInterceptor SNIP = new ACLInterceptor();
    private static final MethodInterceptor BLOG = new BlogACLInterceptor();
  }

  public static Object wrap(Object object) {
    if (object instanceof SnipImpl impl) {
      Object proxy = wrap(object, Interceptors.SNIP);
      impl.setProxy((Snip) proxy);
      return proxy;
    } else if (object instanceof BlogImpl) {
      return wrap(object, Interceptors.BLOG);
    }
    // already wrapped
    return object;
  }

  /**
   * @param interceptors called in the given order, the first one is the outermost
   */
  public static Object wrap(Object object, MethodInterceptor... interceptors) {
    ProxyFactory factory = new ProxyFactory(object);
    factory.setOpaque(true);
    for (MethodInterceptor interceptor : interceptors) {
      factory.addAdvice(interceptor);
    }
    return factory.getProxy(Aspects.class.getClassLoader());
  }
}
