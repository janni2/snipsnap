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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.net.FileUploadServlet;
import org.snipsnap.snip.XMLSnipImport;
import org.snipsnap.api.user.User;
import org.springframework.beans.factory.ObjectProvider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class DatabaseImport implements SetupHandler {
  private static final Logger LOG = LoggerFactory.getLogger(DatabaseImport.class);

  private final ObjectProvider<XMLSnipImport> snipImport;

  public DatabaseImport(ObjectProvider<XMLSnipImport> snipImport) {
    this.snipImport = snipImport;
  }

  private ImportThread workerThread;

  public String getName() {
    return "import";
  }

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    if (workerThread != null && workerThread.isAlive()) {
      setRunning(workerThread, request.getSession());
      return errors;
    } else if (workerThread != null) {
      request.getSession().removeAttribute("running");
      if(workerThread.getErrors() != null) {
        errors.putAll(workerThread.getErrors());
      } else {
        errors.put("message", "import.okay");
      }
      workerThread = null;
      return errors;
    }

    if (request.getContentType() != null && request.getContentType().startsWith("multipart/form-data")) {

      boolean overwrite = request.getParameter("import.overwrite") != null;
      String importTypes[] = request.getParameterValues("import.types");
      request.setAttribute("importOverwrite", overwrite ? "true" : "false");
      request.setAttribute("importTypes", importTypes);

      int importMask = overwrite ? XMLSnipImport.OVERWRITE : 0;
      for (int i = 0; importTypes != null && i < importTypes.length; i++) {
        if ("users".equals(importTypes[i])) {
          importMask = importMask | XMLSnipImport.IMPORT_USERS;
          request.setAttribute("importTypeUsers", "true");
        }
        if ("snips".equals(importTypes[i])) {
          importMask = importMask | XMLSnipImport.IMPORT_SNIPS;
          request.setAttribute("importTypeSnips", "true");
        }
      }

      try {
        Part file = FileUploadServlet.getFile(request, "import.file");
        // the import goes on after this request, then its files are deleted
        if (importMask == XMLSnipImport.OVERWRITE) {
          errors.put("import.types", "import.types");
        } else if (file != null && file.getSize() > 0) {
          InputStream in = new ByteArrayInputStream(file.getInputStream().readAllBytes());
          ImportThread importThread = new ImportThread(in, importMask);
          importThread.start();
          workerThread = importThread;
          setRunning(importThread, request.getSession());
        } else {
          errors.put("import.file", "import.file");
        }
      } catch (IOException e) {
        errors.put("message", "import.failed");
      }
    }
    return errors;
  }

  private void setRunning(ImportThread workerThread, HttpSession session) {
    @SuppressWarnings("unchecked")
    Map<String, Object> statusMap = (Map<String, Object>) session.getAttribute("running");
    if (null == statusMap) {
      statusMap = new HashMap<>();
    }
    statusMap.put("current", workerThread.getCurrent());
    statusMap.put("import", "true");
    session.setAttribute("running", statusMap);
  }

  class ImportThread extends Thread {
    private User user;
    private InputStream file;
    private int mask;

    private AtomicInteger status;

    private Map<String, String> errors = null;

    public Map<String, String> getErrors() {
      return errors;
    }

    public int getCurrent() {
      if (null == status) {
        return 0;
      }
      return status.get();
    }

    public ImportThread(InputStream file, int mask) {
      this.file = file;
      this.mask = mask;
      this.user = Application.get().getUser();
    }

    public void run() {
      Application.get().setUser(user);

      status = XMLSnipImport.getStatus();

      try {
        snipImport.getObject().load(file, mask);
      } catch (Exception e) {
        LOG.error("unable to import snips", e);
        errors = new HashMap<>();
        errors.put("message", "import.failed");
      }
    }
  }
}

