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

import java.util.Vector;

/**
 * A handler that needs the login of the HTTP request.
 */
public abstract class AuthXmlRpcHandler implements XmlRpcHandler {
  protected abstract boolean authenticate(String user, String password);

  protected Object execute(String method, Vector<Object> params, String user, String password) throws Exception {
    if (authenticate(user, password)) {
      return execute(method, params);
    } else {
      throw new XmlRpcException(0, "Username or password does not match");
    }
  }

  protected Object execute(String method, Vector<Object> params) throws Exception {
    return XmlRpcServer.invoke(this, method.substring(method.indexOf('.') + 1), params);
  }
}
