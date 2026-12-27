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
import org.snipsnap.versioning.VersionInfo;
import org.snipsnap.util.SafeFile;
import org.snipsnap.util.SafeXml;
import org.apache.commons.codec.binary.Base64;
import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.dom4j.ElementHandler;
import org.dom4j.ElementPath;
import org.dom4j.io.SAXReader;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.container.Components;
import org.snipsnap.components.IndexerService;
import org.snipsnap.util.IntHolder;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.storage.SnipSerializer;
import org.snipsnap.snip.storage.UserSerializer;
import org.snipsnap.user.UserManager;
import org.snipsnap.versioning.VersionManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;

/**
 * Helper class for importing serialized database backups.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class XMLSnipImport {
  private static final Logger LOG = LoggerFactory.getLogger(XMLSnipImport.class);

  public final static int IMPORT_USERS = 0x01;
  public final static int IMPORT_SNIPS = 0x02;
  public final static int OVERWRITE = 0x04;

  private static final ThreadLocal<IntHolder> instance = ThreadLocal.withInitial(() -> new IntHolder(0));

  public static IntHolder getStatus() {
    return instance.get();
  }

  /**
   * Load snips and users into the SnipSpace from an xml document out of a stream.
   *
   * @param in    the input stream to load from
   * @param flags whether or not to overwrite existing content
   */
  public static void load(InputStream in, final int flags) throws IOException {
    SAXReader saxReader = SafeXml.createReader();
    try {
      saxReader.addHandler("/snipspace/user", new ElementHandler() {
        public void onStart(ElementPath elementPath) {
          // nothing to do here ...
        }

        public void onEnd(ElementPath elementPath) {
          Element userElement = elementPath.getCurrent();
          if ((flags & IMPORT_USERS) != 0) {
            try {
              XMLSnipImport.loadUser(elementPath.getCurrent(), flags);
            } catch (Exception e) {
              LOG.error("error importing user: {}", userElement.elementText("login"), e);
            }
            getStatus().inc();
          }
          // prune the element to save memory
          userElement.detach();
        }
      });

      saxReader.addHandler("/snipspace/snip", new ElementHandler() {
        public void onStart(ElementPath elementPath) {
          // nothing to do here ...
        }

        public void onEnd(ElementPath elementPath) {
          Element snipElement = elementPath.getCurrent();
          if ((flags & IMPORT_SNIPS) != 0) {
            try {
              XMLSnipImport.loadSnip(snipElement, flags);
            } catch (Exception e) {
              LOG.error("error importing snip: {}", snipElement.elementText("name"), e);
            }
            getStatus().inc();
          }
          // prune the element to save memory
          snipElement.detach();
        }
      });


      // add a reader wrapper to remove illegal characters from input stream
      // it looks like the database export (XMLWriter) allows these to get through
      InputStreamReader reader = new InputStreamReader(in, "UTF-8") {
        public int read(char[] chars, int start, int length) throws IOException {
          int n = super.read(chars, start, length);
          for (int i = start; i < start + n; i++) {
            chars[i] = SafeXml.legal(chars[i]);
          }
          return n;
        }
      };

      saxReader.read(reader);
      LOG.info("imported {} data records", getStatus().getValue());
    } catch (DocumentException e) {
      LOG.warn("unable to parse document", e);
      throw new IOException("Error parsing document: " + e);
    }
  }

  /**
   * Load a user object from a serialized xml element
   *
   * @param userElement the xml user element
   * @param flags       flags indicating overwriting any existing users or not
   */
  public static void loadUser(Element userElement, int flags) {
    Map<String, Object> userMap = UserSerializer.getInstance().getElementMap(userElement);
    userMap.remove(UserSerializer.USER_APPLICATION);

    String login = (String) userMap.get(UserSerializer.USER_NAME);
    String passwd = (String) userMap.get(UserSerializer.USER_PASSWORD);
    String email = (String) userMap.get(UserSerializer.USER_EMAIL);

    UserManager userManager = Components.getComponent(UserManager.class);
    User user = null;
    if (userManager.exists(login)) {
      if ((flags & OVERWRITE) == 0) {
        LOG.debug("ignoring to import user '{}'", login);
        return;
      }
      LOG.debug("loading existing user '{}'", login);
      user = userManager.load(login);
    } else {
      LOG.debug("creating user '{}'", login);
      user = userManager.create(login, passwd, email);
    }

    user = UserSerializer.getInstance().deserialize(userMap, user);
    userManager.systemStore(user);
  }

  public static void loadSnip(Element snipElement, int flags) {
    Map<String, Object> snipMap = SnipSerializer.getInstance().getElementMap(snipElement);
    snipMap.remove(SnipSerializer.SNIP_APPLICATION);

    String name = (String) snipMap.get(SnipSerializer.SNIP_NAME);
    String content = (String) snipMap.get(SnipSerializer.SNIP_CONTENT);

    // refuse a snip with a wrong place for an attachment before anything is changed
    attachmentFiles(snipElement);

    SnipSpace space = Components.getComponent(SnipSpace.class);
    Snip snip = null;
    boolean known = space.exists(name);
    if (known) {
      LOG.debug("loading existing snip '{}'", name);
      snip = space.load(name);
      if ((flags & OVERWRITE) == 0) {
        snip.setContent(snip.getContent() + content);
        snipMap.remove(SnipSerializer.SNIP_CONTENT);
      }
    } else {
      LOG.debug("creating snip '{}'", name);
      snip = space.create(name, content);
    }
    snipMap.put(SnipSerializer.SNIP_NAME, snip.getName());

    UserManager um = Components.getComponent(UserManager.class);
    User importUser = Application.get().getUser();

    // check existing users
    if (!um.exists((String) snipMap.get(SnipSerializer.SNIP_CUSER))) {
      snipMap.put(SnipSerializer.SNIP_CUSER, importUser.getLogin());
    }
    if (!um.exists((String) snipMap.get(SnipSerializer.SNIP_MUSER))) {
      snipMap.put(SnipSerializer.SNIP_MUSER, importUser.getLogin());
    }
    if (!um.exists((String) snipMap.get(SnipSerializer.SNIP_OUSER))) {
      snipMap.put(SnipSerializer.SNIP_OUSER, importUser.getLogin());
    }

    // first restore attached files, then remove the data element
    restoreAttachments(snipElement);
    snip = SnipSerializer.getInstance().deserialize(snipMap, snip);
    restoreVersions(snipElement, snip, known);
    snip.getBackLinks().getSize();
    // ensure that the configuration snip is stored normally
    // so the configuration is updated
    if (Configuration.SNIPSNAP_CONFIG.equals(snip.getName())) {
      space.store(snip);
    } else {
      space.systemStore(snip);
    }
    // the search and the browsers would still have the old text
    if (known) {
      Components.getComponent(IndexerService.class).index(snip);
    }
    space.setETag();
  }

  /** Where the attached files belong, a place outside of the directory for attachments is refused. */
  private static Map<Element, File> attachmentFiles(Element snipEl) {
    File attRoot = Application.get().getConfiguration().getFilePath();
    Map<Element, File> files = new LinkedHashMap<>();
    Element attachmentsEl = snipEl.element("attachments");
    if (null != attachmentsEl) {
      for (Element att : attachmentsEl.elements("attachment")) {
        files.put(att, SafeFile.resolve(attRoot, att.elementTextTrim("location")));
      }
    }
    return files;
  }

  private static void restoreAttachments(Element snipEl) {
    attachmentFiles(snipEl).forEach((att, attFile) -> {
      Element data = att.element("data");
      if (data != null) {
        // make sure the directory hierarchy exists
        attFile.getParentFile().mkdirs();
        try {
          Files.write(attFile.toPath(), Base64.decodeBase64(data.getText()));
        } catch (IOException e) {
          LOG.error("unable to store attachment", e);
        }
        data.detach();
      }
    });
  }

  /**
   * A new snip gets the versions with their numbers. If the snip was there before, its own versions are kept and
   * only those are added which it does not have yet.
   */
  private static void restoreVersions(Element snipEl, Snip snip, boolean known) {
    VersionManager versionManager = Components.getComponent(VersionManager.class);
    List<Snip> versions = new ArrayList<>();
    Element versionsEl = snipEl.element("versions");
    if (versionsEl != null) {
      for (Element versionEl : versionsEl.elements("snip")) {
        Snip version = SnipSerializer.getInstance().deserialize(versionEl, SnipFactory.createSnip("", ""));
        version.setName(snip.getName());
        // not the one of the installation it comes from
        version.setApplication(snip.getApplication());
        versions.add(version);
      }
    }
    versions.sort(Comparator.comparingInt(Snip::getVersion));

    if (!known) {
      versions.forEach(versionManager::storeVersion);
      return;
    }

    List<VersionInfo> history = versionManager.getHistory(snip);
    Set<Timestamp> times = new HashSet<>();
    int last = 0;
    for (VersionInfo info : history) {
      times.add(info.getMTime());
      last = Math.max(last, info.getVersion());
    }
    Snip newest = last > 0 ? versionManager.loadVersion(snip, last) : null;
    for (Snip version : versions) {
      if (!times.contains(version.getMTime()) && !sameText(newest, version)) {
        version.setVersion(++last);
        versionManager.storeVersion(version);
        newest = version;
      }
    }

    // the last version has to be what the page shows, and the next change must not replace a version
    snip.setVersion(last);
    if (!sameText(newest, snip)) {
      snip.setVersion(last + 1);
      versionManager.storeVersion(snip);
    }
  }

  private static boolean sameText(Snip one, Snip other) {
    // XML does not keep the line ends of Windows
    return null != one &&
      one.getContent().replace("\r\n", "\n").equals(other.getContent().replace("\r\n", "\n"));
  }
}
