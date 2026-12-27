/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This pr  ogram is free software; you can redistribute it and/or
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

package org.snipsnap.util.mail;

import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.config.ConfigurationManager;
import org.snipsnap.container.Component;
import org.snipsnap.net.FileUploadServlet;
import org.snipsnap.snip.Blog;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Reads mails with POP3 and posts them to the weblog. The subject has to start with a password.
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class PostDaemon extends TimerTask implements Component {
  private static final Logger LOG = LoggerFactory.getLogger(PostDaemon.class);

  private static final long MINUTE = 60 * 1000;
  private static final int MINIMUM_INTERVAL = 5;
  private static final int POP3_PORT = 110;

  record Image(String name, String type, byte[] data) {
  }

  record Post(String title, String text, List<Image> images) {
  }

  interface Weblog {
    void post(Post post) throws Exception;
  }

  private final ObjectProvider<SnipSpace> space;
  private final UserManager users;
  private final AttachmentStorage attachments;
  private final Map<String, Long> nextRuns = new HashMap<>();

  /** Starts to look for mails, the interval of each application is checked every minute. */
  public PostDaemon(ObjectProvider<SnipSpace> space, UserManager users, AttachmentStorage attachments) {
    this.space = space;
    this.users = users;
    this.attachments = attachments;
    new Timer("mail to weblog", true).schedule(this, MINUTE, MINUTE);
  }

  public void run() {
    try {
      ConfigurationManager configurations = ConfigurationManager.getInstance();
      Iterator<String> oids = configurations.getOids();
      while (oids.hasNext()) {
        String oid = oids.next();
        check(oid, configurations.getConfiguration(oid));
      }
    } catch (RuntimeException e) { // it would end the timer
      LOG.warn("unable to look for mails", e);
    }
  }

  private void check(String oid, Configuration config) {
    String host = config.getMailPop3Host();
    String user = config.getMailPop3User();
    String password = config.getMailBlogPassword();
    if (isEmpty(host) || isEmpty(user) || isEmpty(password)) {
      return;
    }
    long now = System.currentTimeMillis();
    if (now < nextRuns.getOrDefault(oid, 0L)) {
      return;
    }
    int minutes;
    try {
      minutes = Integer.parseInt(config.getMailPop3Interval());
    } catch (NumberFormatException e) {
      minutes = 0;
    }
    if (minutes < MINIMUM_INTERVAL) {
      LOG.warn("no mails are fetched from {}, the interval has to be at least {} minutes", host, MINIMUM_INTERVAL);
      nextRuns.put(oid, now + 60 * MINUTE);
      return;
    }
    nextRuns.put(oid, now + minutes * MINUTE);

    Application app = Application.forceGet();
    app.storeObject(Application.OID, oid);
    app.setConfiguration(config);
    app.setUser(users.load(config.getAdminLogin()));
    try {
      fetch(host, POP3_PORT, user, config.getMailPop3Password(), password, this::post);
    } catch (MessagingException e) {
      LOG.warn("unable to fetch mails from {}", host, e);
    }
  }

  private static boolean isEmpty(String value) {
    return value == null || value.isBlank();
  }

  /** Images belong to the post, so it has to exist before they can be stored. */
  private void post(Post post) {
    Blog blog = space.getObject().getBlog();
    Snip snip = post.title().isEmpty() ? blog.post(post.text()) : blog.post(post.text(), post.title());
    try {
      for (Image image : post.images()) {
        FileUploadServlet.attach(snip, image.name(), image.type(), new ByteArrayInputStream(image.data()), attachments);
      }
      space.getObject().systemStore(snip);
    } catch (IOException | RuntimeException e) { // the mail must not be posted again
      LOG.warn("unable to store the images of {}", snip.getName(), e);
    }
  }

  /** Posts all mails with the password. They are deleted afterwards, all other mails are left alone. */
  static void fetch(String host, int port, String user, String pop3Password, String password, Weblog weblog)
      throws MessagingException {
    Properties properties = new Properties();
    properties.put("mail.pop3.connectiontimeout", "30000");
    properties.put("mail.pop3.timeout", "30000");
    int refused = 0;
    try (Store store = Session.getInstance(properties).getStore("pop3")) {
      store.connect(host, port, user, pop3Password);
      try (Folder folder = store.getFolder("INBOX")) {
        folder.open(Folder.READ_WRITE);
        for (Message message : folder.getMessages()) {
          String subject = null;
          try {
            subject = message.getSubject();
            if (subject == null || !subject.startsWith(password)) {
              refused++;
              continue;
            }
            weblog.post(read(message, subject.substring(password.length()).replaceAll("\\s+", " ").trim()));
            message.setFlag(Flags.Flag.DELETED, true);
          } catch (Exception e) { // must not keep the other mails from being posted
            LOG.warn("unable to post mail {}", message.getMessageNumber(), e);
          }
        }
      }
    }
    if (refused > 0) {
      LOG.info("{} mails at {} are left alone, their subject does not start with the password", refused, host);
    }
  }

  private static Post read(Part mail, String title) throws MessagingException, IOException {
    StringBuilder text = new StringBuilder();
    StringBuilder html = new StringBuilder();
    List<Image> images = new ArrayList<>();
    read(mail, text, html, images);
    if (text.toString().isBlank() && !html.isEmpty()) {
      text.insert(0, toText(html.toString()));
    }
    for (Image image : images) {
      text.append("\n{image:").append(image.name()).append("}\n");
    }
    return new Post(title, text.toString(), images);
  }

  private static void read(Part part, StringBuilder text, StringBuilder html, List<Image> images)
      throws MessagingException, IOException {
    if (part.isMimeType("multipart/*")) {
      Multipart parts = (Multipart) part.getContent();
      for (int i = 0; i < parts.getCount(); i++) {
        read(parts.getBodyPart(i), text, html, images);
      }
    } else if (part.isMimeType("text/plain")) {
      text.append(getText(part));
    } else if (part.isMimeType("text/html")) {
      html.append(getText(part));
    } else if (part.isMimeType("image/*")) {
      String type = part.getContentType().replaceAll("[;\\s].*", "").toLowerCase();
      try (InputStream in = part.getInputStream()) {
        images.add(new Image(getImageName(part.getFileName(), type, images.size() + 1), type, in.readAllBytes()));
      }
    }
  }

  private static String getText(Part part) throws MessagingException, IOException {
    try {
      return (String) part.getContent();
    } catch (UnsupportedEncodingException e) {
      try (InputStream in = part.getInputStream()) {
        return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
      }
    }
  }

  /** The name is used in a macro and as the name of a file. The number keeps images apart that are called the same. */
  private static String getImageName(String name, String type, int number) {
    String extension = type.substring(type.indexOf('/') + 1).replaceAll("\\W.*", "");
    String safe = name == null ? "" : name.replaceAll("^.*[/\\\\]", "").replaceAll("[^\\p{L}\\p{N}._-]", "_");
    int dot = safe.lastIndexOf('.');
    if (dot >= 0) {
      extension = dot + 1 < safe.length() ? safe.substring(dot + 1) : extension;
      safe = safe.substring(0, dot);
    }
    return "image-" + number + (safe.isEmpty() ? "" : "-" + safe) + "." + extension;
  }

  private static String toText(String html) {
    String text = html.replaceAll("(?is)<(style|script|head)\\b.*?</\\1>", "").replaceAll("\\s+", " ")
        .replaceAll("(?i) ?<(br|/p|/div|/li|/h\\d|/tr)\\b[^>]*> ?", "\n").replaceAll("<[^>]*>", "");
    return HtmlUtils.htmlUnescape(text).trim();
  }
}
