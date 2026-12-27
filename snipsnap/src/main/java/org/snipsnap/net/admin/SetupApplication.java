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
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.config.InitializeDatabase;
import org.snipsnap.net.FileUploadServlet;
import org.snipsnap.net.filter.MultipartWrapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.springframework.beans.factory.ObjectProvider;

public class SetupApplication implements SetupHandler {
  private static final Logger LOG = LoggerFactory.getLogger(SetupApplication.class);

  private final ObjectProvider<SnipSpace> space;
  private final ObjectProvider<AttachmentStorage> attachments;

  public SetupApplication(ObjectProvider<SnipSpace> space, ObjectProvider<AttachmentStorage> attachments) {
    this.space = space;
    this.attachments = attachments;
  }

  public String getName() {
    return "application";
  }

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    config.setName(request.getParameter(Configuration.APP_NAME));
    config.setTagline(request.getParameter(Configuration.APP_TAGLINE));
    if (request instanceof MultipartWrapper mpRequest) {
      try {
        if (config.isConfigured()) {
          SnipSpace space = this.space.getObject();
          Snip snip = space.load(Configuration.SNIPSNAP_CONFIG);
          String logoName = FileUploadServlet.uploadFile(request, snip, attachments.getObject(), space);
          if (logoName != null && !"".equals(logoName)) {
            config.setLogo(logoName);
          }
        } else {
          String fileName = mpRequest.getFileName("file");
          if (fileName != null && !"".equals(fileName)) {
            String logoFileName = FileUploadServlet.getCanonicalFileName(mpRequest.getFileName("file"));
            String logoFileType = mpRequest.getFileContentType("file");
            if (logoFileType.startsWith("image")) {
              InputStream logoFileIs = mpRequest.getFileInputStream("file");
              File logoFile = File.createTempFile("SnipSnapLogo", null);
              FileOutputStream imageOut = new FileOutputStream(logoFile);
              byte buffer[] = new byte[8192];
              int len = 0;
              while ((len = logoFileIs.read(buffer)) != -1) {
                imageOut.write(buffer, 0, len);
              }
              imageOut.close();
              logoFileIs.close();
              config.setLogo(logoFileName);
              config.set(InitializeDatabase.LOGO_FILE, logoFile.getPath());
              config.set(InitializeDatabase.LOGO_FILE_TYPE, logoFileType);
            } else {
              errors.put(Configuration.APP_LOGO, Configuration.APP_LOGO + ".type");
            }
          }

        }
      } catch (IOException e) {
        errors.put(Configuration.APP_LOGO, Configuration.APP_LOGO);
        LOG.error("unable to store the logo", e);
      }
    }

    if (!config.isConfigured()) {
      String usage = request.getParameter("usage");
      if ("public".equals(usage)) {
        config.setPermRead("allow");
        config.setPermRegister("allow");
        config.setPermWeblogsPing("allow");
      } else if ("closed".equals(usage)) {
        config.setPermRead("deny");
        config.setPermRegister("deny");
        config.setPermWeblogsPing("deny");
      } else if ("intranet".equals(usage)) {
        config.setPermRead("deny");
        config.setPermWeblogsPing("deny");
      }
      request.getSession().setAttribute(ConfigureServlet.ATT_USAGE, usage);
    }


    String name = config.getName();
    if (null == name || "".equals(name)) {
      errors.put(Configuration.APP_NAME, Configuration.APP_NAME);
    }

    return errors;
  }
}
