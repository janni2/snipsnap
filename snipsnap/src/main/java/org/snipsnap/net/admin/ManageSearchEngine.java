/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002,2003 Fraunhofer Gesellschaft
 * Fraunhofer Institut for Computer Architecture and Software Technology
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
package org.snipsnap.net.admin;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipSpace;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;

public class ManageSearchEngine implements SetupHandler {
  private final ObjectProvider<SnipSpace> space;

  public ManageSearchEngine(ObjectProvider<SnipSpace> space) {
    this.space = space;
  }

  public String getName() {
    return "search";
  }

  private Map<String, Thread> indexerThreads = new HashMap<>();

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    if (request.getParameter("reset") != null) {
      final String appOid = (String) Application.get().getObject(Application.OID);
      Thread indexerThread = indexerThreads.get(appOid);
      if (indexerThread != null && indexerThread.isAlive()) {
        if (request.getSession().getAttribute("running") == null) {
          request.getSession().setAttribute("running", new HashMap<>());
        }
        return errors;
      } else if (indexerThread != null) {
        request.getSession().removeAttribute("running");
        indexerThreads.remove(appOid);
        indexerThread = null;
      }
      indexerThread = new Thread() {
        public void run() {
          Application.get().storeObject(Application.OID, appOid);
          space.getObject().reIndex();
        }
      };
      indexerThread.start();
      request.getSession().setAttribute("indexerThread", indexerThread);
      request.getSession().setAttribute("running", new HashMap<>());
    }

    return errors;
  }
}
