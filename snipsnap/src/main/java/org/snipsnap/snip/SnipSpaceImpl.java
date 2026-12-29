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
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.label.Labels;
import org.snipsnap.date.Times;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.Permissions;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.api.snip.SnipEvent;
import org.snipsnap.snip.storage.MemorySnipStorage;
import org.snipsnap.api.storage.SearchableSnipStorage;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.user.Digest;
import org.snipsnap.util.Queue;
import org.snipsnap.versioning.VersionManager;
import org.snipsnap.components.IndexerService;
import org.springframework.context.ApplicationEventPublisher;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

import org.snipsnap.api.snip.Snip;

/**
 * SnipSpace implementation handles all the operations with snips like
 * loading, storing, searching etc.
 *
 * @author Stephan J. Schmidt  F
 * @version $Id$
 */

public class SnipSpaceImpl implements SnipSpace {
  private static final Logger LOG = LoggerFactory.getLogger(SnipSpaceImpl.class);

  private final Queue changed = new Queue();
  // snips which were only viewed, they are stored every few minutes
  private final List<Snip> delayed = new ArrayList<>();

  private String eTag;
  private final SearchableSnipStorage storage;
  private VersionManager versionManager;
  private IndexerService indexer;
  private final ApplicationEventPublisher events;
  private final AttachmentStorage attachmentStorage;

  private final Map<String, Blog> blogs = new ConcurrentHashMap<>();
  private final Configuration config;

  public SnipSpaceImpl(SnipStorage storage,
                       VersionManager versionManager,
                       IndexerService indexer,
                       ApplicationEventPublisher events,
                       AttachmentStorage attachmentStorage, Configuration config) {
    this.config = config;
    this.versionManager = versionManager;
    this.indexer = indexer;
    this.events = events;
    this.attachmentStorage = attachmentStorage;

    // a database can keep the snips that are not used and searches on its own, everything else needs all snips in memory
    boolean onlyUsed = "cache".equals(config.getCache());
    this.storage = onlyUsed && storage instanceof SearchableSnipStorage searchable ? searchable : new MemorySnipStorage(storage);

    changed.fill(this.storage.storageByRecent(50));

    setETag();

    int interval = 5 * 60 * 1000;
    new Timer("delayed snips", true).schedule(new TimerTask() {
      public void run() {
        storeDelayed();
      }
    }, interval, interval);
  }

  private void storeDelayed() {
    List<Snip> snips;
    synchronized (delayed) {
      snips = new ArrayList<>(delayed);
      delayed.clear();
    }
    for (Snip snip : snips) {
      try {
        systemStore(snip);
      } catch (RuntimeException e) {
        // an error would end the timer
        LOG.error("unable to store snip '{}'", snip.getName(), e);
      }
    }
  }

  public String getETag() {
    return "\"" + eTag + "\"";
  }

  public Blog getBlog() {
    return getBlog(config.getStartSnip());
  }

  // Perhaps add getBlog(Snip)
  public Blog getBlog(String name) {
    if (null == name) {
      return getBlog();
    }
    return blogs.computeIfAbsent(name, key -> (Blog) Aspects.wrap(new BlogImpl(this, key, config)));
  }

  // A snip is changed by the user (created, stored)
  public void changed(Snip snip) {
    changed.add(snip);
    setETag();
  }

  public void setETag() {
    eTag = Digest.getDigest(Instant.now().toString());
  }

  public int getSnipCount() {
    return storage.storageCount();
  }

  public List<Snip> getChanged() {
    return getChanged(15);
  }

  public List<Snip> getChanged(int count) {
    return changed.get(count);
  }

  public List<Snip> getAll() {
    return storage.storageAll();
  }

  public List<Snip> getSince(Instant date) {
    return storage.storageByDateSince(date);
  }

  public List<Snip> getByDate(String nameSpace, String start, String end) {
    return storage.storageByDateInName(nameSpace, start, end);
  }

  /**
   * A list of Snips, ordered by "hotness", currently
   * viewcount.
   *
   * @param count number of snips in the result
   * @return List of snips, ordered by hotness
   */
  public List<Snip> getHot(int count) {
    return storage.storageByHotness(count);
  }

  public List<Snip> getComments(Snip snip) {
    return storage.storageByComments(snip);
  }

  public List<Snip> getByUser(String login) {
    return storage.storageByUser(login);
  }

  public List<Snip> getChildren(Snip snip) {
    return storage.storageByParent(snip);
  }

  public void reIndex() {
    try {
      indexer.rebuild(getAll());
    } catch (IOException e) {
      LOG.error("unable to re-index SnipSpace", e);
    }
  }

  public boolean exists(String name) {
    return null != load(name);
  }

  public Snip[] match(String pattern) {
    return storage.match(pattern);
  }

  public Snip[] match(String start, String end) {
    return storage.match(start, end);
  }

  public Snip load(String name) {
    return storage.storageLoad(name);
  }

  public void store(Snip snip) {
    Application app = Application.get();
    changed(snip);
    snip.setMUser(app.getUser().getLogin());
    snip.setMTime(Times.now());
    synchronized (snip) {
      snip.setVersion(snip.getVersion() + 1);
    }
    versionManager.storeVersion(snip);
    indexer.index(snip);
    systemStore(snip);
    publish(SnipEvent.Type.CHANGED, snip);
  }

  /**
   * Method with with wich the system can store snips.
   * This methode does not change the mTime, the mUser,
   * reindex the snip or add the snip to the modified list
   *
   * @param snip The snip to store
   */
  public void systemStore(Snip snip) {
    storage.storageStore(snip);
  }

  public void systemStore(List<Snip> snips) {
    storage.storageStore(snips);
  }

  /**
   * Delays the storage of a snip for some time. Some information
   * in a snip are changeg every view. To not store a snip every
   * time it is viewed, delay the store and wait until some changes
   * are cummulated. Should only be used, when the loss of the
   * changes is tolerable.
   *
   * @param snip Snip to delay for storage
   */
  public void delayedStore(Snip snip) {
    LOG.debug("delayedStore");
    synchronized (delayed) {
      if (!delayed.contains(snip)) {
        delayed.add(snip);
      }
    }
  }

  private void publish(SnipEvent.Type type, Snip snip) {
    LOG.info("{} {}", type, snip.getName());
    events.publishEvent(new SnipEvent(type, snip));
  }

  public Snip create(String name, String content) {
    name = name.trim();
    Snip snip = storage.storageCreate(name, content);
    versionManager.storeVersion(snip);
    changed(snip);
    indexer.index(snip);
    publish(SnipEvent.Type.CREATED, snip);
    return snip;
  }

  public Snip copy(Snip snip, String newName) {
    Snip copy = create(newName, snip.getContent());
    copy.setLabels(new Labels(copy, snip.getLabels().toString()));
    copy.setAttachments(snip.getAttachments().copy(copy.getName(), attachmentStorage));
    store(copy);
    // last, because the copy may be locked for the user from here on
    copy.setPermissions(new Permissions(snip.getPermissions().toString()));
    systemStore(copy);
    return copy;
  }

  public void remove(Snip snip) {
    publish(SnipEvent.Type.REMOVED, snip);
    synchronized (delayed) {
      delayed.remove(snip);
    }
    changed.remove(snip);
    storage.storageRemove(snip);
    indexer.removeIndex(snip);
  }
}