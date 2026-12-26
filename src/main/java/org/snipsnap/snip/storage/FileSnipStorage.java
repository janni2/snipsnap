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

package org.snipsnap.snip.storage;

import java.util.Map;
import org.snipsnap.util.SafeFile;
import org.radeox.util.logging.Logger;
import org.snipsnap.api.app.Application;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.snip.Links;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.api.storage.CacheableStorage;
import org.snipsnap.user.Permissions;
import org.snipsnap.util.ApplicationAwareMap;
import org.snipsnap.versioning.VersionInfo;
import org.snipsnap.api.storage.VersionStorage;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.sql.Timestamp;
import java.util.*;

/**
 * SnipStorage backend that uses files for persisting data. This storage
 * has limitations in the snip name length and possibly characters as well
 * since not all filesystems can store UTF-8 file names.
 *
 * This Storage navigates to the correct directory. Sub classes should
 * then persist the snip to one or several files.
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public abstract class FileSnipStorage implements CacheableStorage, VersionStorage, SnipStorage {
  public static final String NOT_SUPPORTED_EXCEPTION_MSG =
      "Method not supported, do not call FileSnipStorage directly";

  protected ApplicationAwareMap<? extends Map<String, Snip>> cache;

  private SnipSerializer serializer = SnipSerializer.getInstance();

  // Cacheable Storage
  public void setCache(ApplicationAwareMap<? extends Map<String, Snip>> cache) {
    this.cache = cache;
  }

  /**
   * Return the directory where all snips are stored
   *
   * @return
   */
  public File getWorkingDir() {
    Application app = Application.get();
    return new File(app.getConfiguration().getFileStore(), "snips");
  }

  /**
   * Return the directory where all snips are stored
   *
   * @param applicationOid
   * @return
   */
  public File getWorkingDir(String applicationOid) {
    Application app = Application.get();
    return app.getConfiguration().getFilePath(applicationOid);
  }

  public void storageRemove(Snip snip) {
    File snipDir = SafeFile.resolve(getWorkingDir(), snip.getName());
    storageRemoveFile(snip, snipDir);
  }

  /**
   * Remove one or more files from the given directory.
   * Subclasses should employ strategies like backup etc.
   *
   * @param snip Snip to remove
   * @param snipDir Directory with the stored snips
   */
  protected abstract void storageRemoveFile(Snip snip, File snipDir);

  protected abstract Map<String, Object> createSnipFromFile(File snipDir) throws IOException;

  /**
   * Load the snip from a directory. Navigate to
   * the correct directory then load and create
   * the snip
   *
   * @param name Name of Snip to load
   * @return
   */
  public Snip storageLoad(String name) {
    Snip snip = null;
    try {
      File snipDir = SafeFile.resolve(getWorkingDir(), name);
      snip = parseSnip(createSnipFromFile(snipDir));
    } catch (IOException | IllegalArgumentException e) {
      Logger.log("unable to load snip", e);
    }
    return snip;
  }

  // VersionStorage

  /**
   * Store a version of the snip to the
   * file system with the given directory
   *
   * @param snip
   * @param versionDir
   */
  protected abstract void storeVersion(Snip snip, File versionDir);


  /**
   * Stora a version of a snip in the storage.
   * Navigates to a directory for the version
   * files, then calls storeVersion() which is
   * implemented in subclasses.
   *
   * @param snip Snip to store
   */
  public void storeVersion(Snip snip) {
    File snipDir = SafeFile.resolve(getWorkingDir(), snip.getName());
    File versionDir = new File(snipDir, "version");
    storeVersion(snip, versionDir);
  }

  /**
   * Return a list of VersionInfo objects for the
   * given snip. Objects should be ordered by decreasing version.
   * Navigates to the directory and scans for versions of snips
   *
   * @param snip Snip for which the revision should be loaded
   * @return
   */
  public List<VersionInfo> getVersionHistory(Snip snip) {
    File snipDir = SafeFile.resolve(getWorkingDir(), snip.getName());
    File versionDir = new File(snipDir, "version");
    List<VersionInfo> versions = getVersionHistory(snip, versionDir);
    return versions;
  }

  /**
   * Return the checker object for this file storage.
   * Depends on the filename that is used by the
   * storage to store snip versions.
   *
   * @return
   */
  protected abstract VersionFileNameChecker getVersionFileNameChecker();

  /**
   * Read snips from the directory and return a list of
   * VersionInfo objects.
   *
   * @param snip Snip to get version history
   * @param versionDir Directory to read versions from
   * @return
   */

  protected List<VersionInfo> getVersionHistory(Snip snip, File versionDir) {
    VersionFileNameChecker checker = getVersionFileNameChecker();

    String[] files = versionDir.list(checker);

//    System.out.println("Version files="+Arrays.asList(files));
    List<VersionInfo> versions = new ArrayList<>();
    try {
      for (int i = 0; i < files.length; i++) {
        String fileName = files[i];
        int version = checker.getVersion(fileName);
        Map<String, Object> map = loadVersion(snip, versionDir, version);
        VersionInfo info = new VersionInfo();
        info.setVersion(version);
        info.setViewCount(Integer.parseInt((String) map.get(SnipSerializer.SNIP_VIEWCOUNT)));
        info.setMUser((String) map.get(SnipSerializer.SNIP_MUSER));
        info.setMTime(new Timestamp(Long.parseLong((String) map.get(SnipSerializer.SNIP_MTIME))));
        info.setSize(((String) map.get(SnipSerializer.SNIP_CONTENT)).length());
        versions.add(info);
      }
    } catch (Exception e) {
      Logger.log("TwoFileSnipStorage: unable read version history of snip" + snip.getName(), e);
    }
    versions.sort(Comparator.comparingInt(VersionInfo::getVersion).reversed());

    return versions;
  }

  /**
   * Load a version of a snip from the file system
   * and the given directory
   *
   * @param snip
   * @param versionDir
   * @return
   */
  protected abstract Map<String, Object> loadVersion(Snip snip, File versionDir, int version) throws IOException;

  /**
   * Load a version of a snip from the storage
   *
   * @param snip Example of a snip to load
   * @param version Version number
   * @return
   */
  public Snip loadVersion(Snip snip, int version) {
    File snipDir = SafeFile.resolve(getWorkingDir(), snip.getName());
    File versionDir = new File(snipDir, "version");
    String name = snip.getName();
    try {
      Snip newSnip = SnipFactory.createSnip(name, "");
      return serializer.deserialize(loadVersion(snip, versionDir, version), newSnip);
    } catch (IOException e) {
      Logger.log("FileSnipStorage: Unable to load version snip " + snip.getName() + " " + version);
    }
    return null;
  }

  /**
   * Store a snip to a given directory. Subclasses should
   * implement this and store the snip to one or more files.
   *
   * @param snip Snip to store
   * @param snipDir Directory to store the snip in
   */
  protected abstract void storeSnip(org.snipsnap.api.snip.Snip snip, File snipDir);

  public void storageStore(List<Snip> snips) {
    Iterator<Snip> iterator = snips.iterator();
    while (iterator.hasNext()) {
      Snip snip = iterator.next();
      storageStore(snip);
    }
  }

  /**
   * Stores a version of a snip in the storage.
   * Navigates to a directory then calls storeSnip() from
   * a subclass to store the snip.
   *
   * @param snip Snip to store
   */
  public void storageStore(org.snipsnap.api.snip.Snip snip) {
    File snipDir = SafeFile.resolve(getWorkingDir(), snip.getName());
    storeSnip(snip, snipDir);
  }

  public Snip storageCreate(String name, String content) {
    org.snipsnap.api.app.Application app = Application.get();
    String applicationOid = (String) app.getObject(Application.OID);
    String login = app.getUser().getLogin();

    Snip snip = SnipFactory.createSnip(name, content);
    Timestamp cTime = new Timestamp(new java.util.Date().getTime());
    Timestamp mTime = (Timestamp) cTime.clone();
    snip.setCTime(cTime);
    snip.setMTime(mTime);
    snip.setCUser(login);
    snip.setMUser(login);
    snip.setOUser(login);
    snip.setPermissions(new Permissions());
    snip.setBackLinks(new Links());
    snip.setSnipLinks(new Links());
    snip.setLabels(new org.snipsnap.api.label.Labels());
    snip.setAttachments(new Attachments());
    snip.setApplication(applicationOid);
    storageStore(snip);
    return SnipFactory.wrap(snip);
  }

  private org.snipsnap.api.snip.Snip parseSnip(Map<String, Object> snipMap) {
    // the application oid is a special for file snip storage
    String applicationOid = (String) snipMap.get(SnipSerializer.SNIP_APPLICATION);
    String name = (String) snipMap.get(SnipSerializer.SNIP_NAME);
    if (cache.get(applicationOid).containsKey(name.toUpperCase())) {
      return cache.get(applicationOid).get(name.toUpperCase());
    }

    org.snipsnap.api.snip.Snip newSnip = SnipFactory.createSnip(name, (String) snipMap.get(SnipSerializer.SNIP_CONTENT));
    Snip snip = serializer.deserialize(snipMap, newSnip);

    // Aspects.setTarget(proxy, snip);
    // return proxy;
    snip = (org.snipsnap.api.snip.Snip) Aspects.wrap(snip);
    cache.get(applicationOid).put(name.toUpperCase(), snip);
    return snip;
  }

  // SnipStorage
  public List<Snip> storageAll() {
    String applicationOid = (String) Application.get().getObject(org.snipsnap.api.app.Application.OID);
    return storageAll(applicationOid);
  }

  public int storageCount() {
    Application app = Application.get();
    File fileStore = new File(app.getConfiguration().getFileStore());
    return traverseFileStore(fileStore, new ArrayList<>()).size();
  }

  public List<Snip> storageAll(String applicationOid) {
    return traverseFileStore(getWorkingDir(applicationOid), new ArrayList<>());
  }

  private List<Snip> traverseFileStore(File root, List<Snip> list) {
    try {
      Map<String, Object> map = createSnipFromFile(root);
      if (null != map) {
        list.add(parseSnip(map));
      }
    } catch (IOException e) {
      // ignored because empty dirs may exist
    }

    File[] files = root.listFiles();
    for (int entry = 0; files != null && entry < files.length; entry++) {
      if (files[entry].isDirectory()) {
        traverseFileStore(files[entry], list);
      }
    }
    return list;
  }

  /** Helper methods
   */

  protected void close(OutputStream out) {
    if (out != null) {
      try {
        out.close();
      } catch (IOException e) {
        // Intentionelly left empty
      }
    }
  }

  protected void close(InputStream in) {
    if (in != null) {
      try {
        in.close();
      } catch (IOException e) {
        // Intentionelly left empty
      }
    }
  }

  /**
   * Not implemented, should be handled on a higher level
   * e.g. QuerySnipStorage
   */
  public List<Snip> storageByHotness(int size) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByUser(final String login) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByDateSince(final Timestamp date) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByRecent(String applicationOid, int size) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG + " : storageByRecent(applicationOid,size)");
  }

  public List<Snip> storageByComments(final Snip parent) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByParent(final Snip parent) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByParentNameOrder(org.snipsnap.api.snip.Snip parent, int count) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByParentModifiedOrder(Snip parent, int count) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public List<Snip> storageByDateInName(String nameSpace, String start, String end) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public Snip[] match(String pattern) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public org.snipsnap.api.snip.Snip[] match(String start, String end) {
    throw new MethodNotSupportedException(NOT_SUPPORTED_EXCEPTION_MSG);
  }

  public class MethodNotSupportedException extends RuntimeException {
    public MethodNotSupportedException(String s) {
      super(s);
    }
  }
}
