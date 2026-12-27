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
package org.snipsnap.snip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;
import org.snipsnap.api.container.Components;
import org.snipsnap.util.IntHolder;
import org.snipsnap.util.SafeXml;
import org.snipsnap.snip.storage.SnipSerializer;
import org.snipsnap.snip.storage.UserSerializer;
import org.snipsnap.api.user.User;
import org.snipsnap.versioning.VersionInfo;
import org.snipsnap.versioning.VersionManager;
import org.apache.commons.codec.binary.Base64;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

import org.snipsnap.api.snip.Snip;

/**
 * Helper class for exporting Snips and users as XML document.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class XMLSnipExport {
  private static final Logger LOG = LoggerFactory.getLogger(XMLSnipExport.class);

  private static final ThreadLocal<IntHolder> instance = ThreadLocal.withInitial(() -> new IntHolder(0));

  public static IntHolder getStatus() {
    return instance.get();
  }

  public static void store(OutputStream out, List<Snip> snips, List<User> users, String filter, List<String> ignoreElements, File fileStore) {
    try {
      OutputFormat outputFormat = new OutputFormat();
      outputFormat.setEncoding("UTF-8");
      outputFormat.setNewlines(true);
      XMLWriter xmlWriter = SafeXml.createWriter(out, outputFormat);
      Element root = DocumentHelper.createElement("snipspace");
      xmlWriter.writeOpen(root);
      storeUsers(xmlWriter, users);
      storeSnips(xmlWriter, snips, filter, ignoreElements, fileStore);
      xmlWriter.writeClose(root);
      xmlWriter.flush();
    } catch (Exception e) {
      LOG.error("unable to export", e);
    }
  }

  private static void storeUsers(XMLWriter xmlWriter, List<User> users) throws IOException {
    if (users != null && users.size() > 0) {
      UserSerializer userSerializer = UserSerializer.getInstance();
      for (User user : users) {
        xmlWriter.write(userSerializer.serialize(user));
        getStatus().inc();
      }
    }
  }

  private static void storeSnips(XMLWriter xmlWriter, List<Snip> snips, String filter, List<String> ignoreElements, File fileStore)
    throws IOException {
    if (snips != null && snips.size() > 0) {
      SnipSerializer snipSerializer = SnipSerializer.getInstance();

      for (Snip snip : snips) {
        if (filter == null || !snip.getName().matches(filter)) {
          Element snipEl = snipSerializer.serialize(snip);
          if (null != ignoreElements) {
            for (String el : ignoreElements) {
              if (snipEl.element(el) != null) {
                snipEl.remove(snipEl.element(el));
              }
            }
          }
          storeAttachments(snipEl, fileStore);
          storeVersions(snipEl, snip);
          xmlWriter.write(snipEl);
        }
        getStatus().inc();
      }
    }
  }

  private static void storeVersions(Element snipEl, Snip snip) {
    SnipSerializer serializer = SnipSerializer.getInstance();

    VersionManager versionManager = Components.getComponent(VersionManager.class);
    List<VersionInfo> snipVersions = versionManager.getHistory(snip);

    Element versionsElement = snipEl.addElement("versions");
    for (VersionInfo versionInfo : snipVersions) {
      Snip versionSnip = versionManager.loadVersion(snip, versionInfo.getVersion());
      Element versionSnipEl = serializer.serialize(versionSnip);
//      versionSnipEl.addAttribute("version", "" + versionInfo.getVersion());
      versionsElement.add(versionSnipEl);
    }
  }

  private static void storeAttachments(Element snipEl, File attRoot) {
    Element attachmentsEl = snipEl.element("attachments");
    for (Element att : attachmentsEl.elements("attachment")) {
      try {
        addAttachmentFile(att, new File(attRoot, att.elementText("location")));
      } catch (Exception e) {
        LOG.error("unable to export attachment", e);
      }
    }
  }

  public static void addAttachmentFile(Element att, File attFile) throws IOException {
    ByteArrayOutputStream data = new ByteArrayOutputStream();
    BufferedInputStream fileIs = new BufferedInputStream(new FileInputStream(attFile));
    int count = 0;
    byte[] buffer = new byte[8192];
    while ((count = fileIs.read(buffer)) != -1) {
      data.write(buffer, 0, count);
    }
    data.close();
    att.addElement("data").addText(new String(Base64.encodeBase64(data.toByteArray()), "UTF-8"));
  }
}
