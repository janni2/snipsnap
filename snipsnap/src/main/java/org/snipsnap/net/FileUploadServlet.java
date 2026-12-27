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
package org.snipsnap.net;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.net.filter.RequestGuard;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.net.filter.MultipartWrapper;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.snip.storage.FileSnipStorage;
import org.snipsnap.user.Roles;
import org.snipsnap.api.user.User;
import org.snipsnap.security.AccessController;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Date;


/**
 * Servlet to store attachments to snips.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class FileUploadServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(FileUploadServlet.class);

  private Roles roles = new Roles();
  private final SnipSpace space;
  private final AttachmentStorage attachmentStorage;
  private final AccessController controller;

  public FileUploadServlet(SnipSpace space, AttachmentStorage attachmentStorage, AccessController controller) {
    this.space = space;
    this.attachmentStorage = attachmentStorage;
    this.controller = controller;
  }

  public void init(ServletConfig servletConfig) throws ServletException {
    super.init(servletConfig);
    roles.add("Editor");
    roles.add("Admin");
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
    throws ServletException, IOException {
    doPost(request, response);
  }

  public void doPost(HttpServletRequest request, HttpServletResponse response)
    throws ServletException, IOException {
    Configuration config = Application.get().getConfiguration();

    // If this is not a multipart/form-data request continue
    String type = request.getHeader("Content-Type");
    if (type != null && type.startsWith("multipart/form-data")) {
      try {
        request = new MultipartWrapper(request, config.getEncoding() != null ? config.getEncoding() : "UTF-8");
      } catch (IllegalArgumentException e) {
        LOG.warn("multipart/form-data wrapper: {}", e.getMessage());
      }
    }

    String snipName = request.getParameter("name");

    if (null == snipName) {
      response.sendRedirect(config.getUrl());
      return;
    }

    Snip snip = space.load(snipName);

    if (request.getParameter("cancel") != null) {
      response.sendRedirect(config.getUrl("/space/" + snip.getNameEncoded()));
      return;
    }


    User user = Application.get().getUser();
    boolean change = request.getParameter("upload") != null || request.getParameter("delete") != null;
    if (change && !RequestGuard.isPost(request, response)) {
      return;
    }
    if (controller.checkPermission(user, AccessController.ADD_ATTACHMENT, snip)) {
      if (request.getParameter("upload") != null) {
        try {
          uploadFile(request, snip, attachmentStorage, space);
        } catch (IOException e) {
          request.setAttribute("error", "I/O Error while uploading.");
          LOG.error("unable to store the uploaded file", e);
        }
      } else if (request.getParameter("delete") != null) {
        String files[] = request.getParameterValues("attfile");

        if (files != null && files.length > 0) {
          Attachments attachments = snip.getAttachments();
          for (int fileNo = 0; fileNo < files.length; fileNo++) {
            Attachment attachment = attachments.getAttachment(files[fileNo]);
            if (null != attachment) {
              attachmentStorage.delete(attachment);
              attachments.removeAttachment(attachment);
            }
          }
          // make sure to store the changed snip
          space.store(snip);
        } else {
          request.setAttribute("error", "Please select files to delete.");
        }
      }
    } else {
      request.setAttribute("error", "You don't have permission to upload or delete files.");
    }

    request.setAttribute("snip", snip);
    request.setAttribute("snip_name", snipName);
    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/upload.jsp");
    dispatcher.forward(request, response);
  }

  public static String uploadFile(HttpServletRequest request, Snip snip, AttachmentStorage attachmentStorage,
                                  SnipSpace space) throws IOException {
    MultipartWrapper wrapper = (MultipartWrapper) request;
    String fileName = wrapper.getParameter("filename");
    String contentType = wrapper.getParameter("mimetype");
    if (null == contentType || contentType.length() == 0) {
      contentType = wrapper.getFileContentType("file");
    }
    // make sure the file name does not contain slashes or backslashes
    if (null == fileName || fileName.length() == 0) {
      fileName = getCanonicalFileName(wrapper.getFileName("file"));
    } else {
      fileName = getCanonicalFileName(fileName);
    }

    InputStream fileInputStream = wrapper.getFileInputStream("file");

    if (fileInputStream != null && fileName != null && fileName.length() > 0 && contentType != null) {

      attach(snip, fileName, contentType, fileInputStream, attachmentStorage);
      space.store(snip);
      return fileName;
    }
    return null;
  }

  /** Stores the file and adds it to the snip, which has to be stored afterwards. */
  public static Attachment attach(Snip snip, String fileName, String contentType, InputStream file,
                                  AttachmentStorage storage) throws IOException {
    File location = new File(snip.getName(), getCanonicalFileName(fileName));
    Attachment attachment = new Attachment(location.getName(), contentType, 0, new Date(), location.getPath());
    try (InputStream in = file; OutputStream out = storage.getOutputStream(attachment)) {
      attachment.setSize(storeAttachment(out, in));
    }
    snip.getAttachments().addAttachment(attachment);
    return attachment;
  }

  // make file name pure without the path
  public static String getCanonicalFileName(String fileName) throws IOException {
    int slashIndex = fileName.lastIndexOf('\\');
    if (slashIndex >= 0) {
      LOG.warn("Windows path detected, cutting off: {}", fileName);
      fileName = fileName.substring(slashIndex + 1);
    }

    slashIndex = fileName.lastIndexOf('/');
    if (slashIndex != -1) {
      LOG.warn("UNIX path detected, cutting off: {}", fileName);
      fileName = fileName.substring(slashIndex + 1);
    }

    if (FileSnipStorage.isReserved(fileName)) {
      throw new IOException("a file of the snip itself has this name");
    }

    return fileName;
  }

  // store file from input stream into a file
  public static int storeAttachment(OutputStream out, InputStream in) throws IOException {
    byte[] buf = new byte[4096];
    int length = 0, size = 0;
    while ((length = in.read(buf)) != -1) {
      out.write(buf, 0, length);
      size += length;
    }
    return size;
  }
}
