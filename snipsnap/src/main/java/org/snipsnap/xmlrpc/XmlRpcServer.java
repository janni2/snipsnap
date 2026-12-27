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

package org.snipsnap.xmlrpc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.UndeclaredThrowableException;
import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calls a public method of a handler. The method <code>blogger.newPost</code> is newPost() of the handler
 * with the name "blogger", the types of the parameters choose between methods of the same name.
 */
public class XmlRpcServer {
  private static final Logger LOG = LoggerFactory.getLogger(XmlRpcServer.class);

  private final Map<String, XmlRpcHandler> handlers = new HashMap<>();

  public void addHandler(XmlRpcHandler handler) {
    handlers.put(handler.getName(), handler);
  }

  /**
   * @param user the login of the HTTP request, null without one
   * @param password the password, null without a login
   * @return the XML of the result or the error
   */
  public byte[] execute(InputStream request, String user, String password) {
    try {
      XmlRpcCodec.Call call = XmlRpcCodec.readCall(request);
      int dot = call.method().lastIndexOf('.');
      XmlRpcHandler handler = dot < 0 ? null : handlers.get(call.method().substring(0, dot));
      if (handler == null) {
        throw new XmlRpcException(0, "unknown method: " + call.method());
      }
      Object result = handler instanceof AuthXmlRpcHandler auth
          ? auth.execute(call.method(), call.params(), user, password)
          : invoke(handler, call.method().substring(dot + 1), call.params());
      return XmlRpcCodec.writeResponse(result);
    } catch (XmlRpcException e) {
      return XmlRpcCodec.writeFault(e.getCode(), e.getMessage());
    } catch (GeneralSecurityException e) {
      return XmlRpcCodec.writeFault(0, e.getMessage());
    } catch (Exception e) {
      LOG.warn("XML-RPC call failed", e);
      return XmlRpcCodec.writeFault(0, e.toString());
    }
  }

  static Object invoke(Object target, String name, List<?> args) throws Exception {
    Class<?>[] types = args.stream().map(XmlRpcServer::getType).toArray(Class<?>[]::new);
    Method method;
    try {
      method = target.getClass().getMethod(name, types);
    } catch (NoSuchMethodException e) {
      throw new XmlRpcException(0, "unknown method or wrong parameters: " + name);
    }
    if (method.getDeclaringClass() == Object.class) {
      throw new XmlRpcException(0, "unknown method or wrong parameters: " + name);
    }
    try {
      return method.invoke(target, args.toArray());
    } catch (InvocationTargetException e) {
      // the permission checks around snips throw exceptions their methods do not declare
      Throwable cause = e.getCause() instanceof UndeclaredThrowableException ? e.getCause().getCause() : e.getCause();
      throw cause instanceof Exception exception ? exception : e;
    }
  }

  private static Class<?> getType(Object arg) {
    if (arg instanceof Integer) {
      return int.class;
    } else if (arg instanceof Boolean) {
      return boolean.class;
    } else if (arg instanceof Double) {
      return double.class;
    }
    return arg.getClass();
  }
}
