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
import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;

/**
 * Servlet for downloading attachments.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class FileDownloadServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(FileDownloadServlet.class);
  private final AttachmentStorage attachmentStorage;

  public FileDownloadServlet(AttachmentStorage attachmentStorage) {
    this.attachmentStorage = attachmentStorage;
  }

  protected long getLastModified(HttpServletRequest request) {
    Snip snip = (Snip) request.getAttribute(SNIP);
    String fileName = (String) request.getAttribute(FILENAME);

    if (snip != null) {
      Attachment attachment = snip.getAttachments().getAttachment(fileName);
      // make sure the attachment exists
      if (attachment != null) {
        return attachment.getDate().toEpochMilli();
      }
    }
    return super.getLastModified(request);
  }

  public void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    doPost(request, response);
  }

  /** Whether the snip has this attached file or the server has an image for it. */
  static boolean exists(ServletContext server, Snip snip, String fileName) throws MalformedURLException {
    return null != snip && (null != snip.getAttachments().getAttachment(fileName)
      || null != server.getResource(defaultImage(snip, fileName)));
  }

  private static String defaultImage(Snip snip, String fileName) {
    return "/images/image-" + snip.getName() + "-" + fileName;
  }

  /** Uploaded HTML or SVG would run its scripts with the rights of the reader. */
  static boolean isSafeInline(String contentType) {
    String type = contentType == null ? "" : contentType.toLowerCase().split("[;\\s]")[0];
    return type.matches("image/(png|gif|jpe?g|pjpeg|webp|bmp|x-icon)|text/plain|text/css|application/pdf|(audio|video)/.+");
  }

  public final static String FILENAME = "filename";
  public final static String SNIP = "snip";

  public void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {


    Snip snip = (Snip) request.getAttribute(SNIP);
    String fileName = (String) request.getAttribute(FILENAME);

    if (snip != null) {
      Attachment attachment = snip.getAttachments().getAttachment(fileName);

      // make sure the attachment exists
      if (attachment != null) {
        response.setContentType(attachment.getContentType());
        if (!isSafeInline(attachment.getContentType())) {
          response.setHeader("Content-Disposition", "attachment");
        }
        response.setContentLength((int) attachment.getSize());
        response.setDateHeader("Last-Modified", attachment.getDate().toEpochMilli());
        BufferedOutputStream out = new BufferedOutputStream(response.getOutputStream());
        BufferedInputStream in = new BufferedInputStream(attachmentStorage.getInputStream(attachment));
        byte buf[] = new byte[4096];
        int length = -1;
        while ((length = in.read(buf)) != -1) {
          out.write(buf, 0, length);
        }
        out.flush();
        in.close();
        out.close();
        return;
      }
      RequestDispatcher dispatcher = request.getRequestDispatcher(defaultImage(snip, fileName));
      dispatcher.forward(request, response);
      return;
    }

    // file does not exist, tell caller
    throw new ServletException("file does not exist: " + fileName);
  }
}
