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

import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.SearchableSnipStorage;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.snip.SnipPostNameComparator;
import org.snipsnap.snip.storage.query.QueryKit;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Keeps all snips of another storage in memory and searches there.
 *
 * @author Stephan J. Schmidt
 */
public class MemorySnipStorage implements SearchableSnipStorage {
  static final Comparator<Snip> nameWithoutPathComparator =
    Comparator.comparing(snip -> snip.getName().substring(snip.getName().lastIndexOf('/') + 1));

  private static final Comparator<Snip> snipPostNameComparator = new SnipPostNameComparator();
  private static final Comparator<Snip> nameComparatorDesc = Comparator.comparing(Snip::getName).reversed();
  private static final Comparator<Snip> mTimeComparatorDesc = Comparator.comparing(Snip::getMTime).reversed();
  private static final Comparator<Snip> cTimeComparator = Comparator.comparing(Snip::getCTime);
  private static final Comparator<Snip> hotnessComparator =
    Comparator.comparingInt((Snip snip) -> snip.getAccess().getViewCount()).reversed();

  private final SnipStorage storage;

  // the snips of every application, sorted by their names in upper case
  private final Map<String, NavigableMap<String, Snip>> applications = new HashMap<>();

  public MemorySnipStorage(SnipStorage storage) {
    this.storage = storage;
  }

  /** Loads the snips of an application when it is used for the first time. */
  private synchronized NavigableMap<String, Snip> snips(String applicationOid) {
    NavigableMap<String, Snip> snips = applications.get(applicationOid);
    if (null == snips) {
      snips = new ConcurrentSkipListMap<>();
      for (Snip snip : storage.storageAll(applicationOid)) {
        snips.putIfAbsent(key(snip.getName()), snip);
      }
      applications.put(applicationOid, snips);
    }
    return snips;
  }

  private NavigableMap<String, Snip> snips() {
    return snips((String) Application.get().getObject(Application.OID));
  }

  private static String key(String name) {
    return name.toUpperCase();
  }

  public Snip[] match(String pattern) {
    return match(pattern, pattern + '\uFFFF');
  }

  public Snip[] match(String start, String end) {
    if (key(start).compareTo(key(end)) > 0) {
      return new Snip[0];
    }
    return snips().subMap(key(start), key(end)).values().toArray(new Snip[0]);
  }

  public Snip storageLoad(String name) {
    return snips().get(key(name));
  }

  public void storageStore(List<Snip> snips) {
    storage.storageStore(snips);
  }

  public void storageStore(Snip snip) {
    storage.storageStore(snip);
  }

  public Snip storageCreate(String name, String content) {
    // has to be loaded first, otherwise the new snip is loaded a second time
    NavigableMap<String, Snip> snips = snips();
    Snip snip = storage.storageCreate(name, content);
    snips.put(key(name), snip);
    return snip;
  }

  public void storageRemove(Snip snip) {
    storage.storageRemove(snip);
    snips(snip.getApplication()).remove(key(snip.getName()));
  }

  public int storageCount() {
    return snips().size();
  }

  public List<Snip> storageAll() {
    return new ArrayList<>(snips().values());
  }

  public List<Snip> storageAll(String applicationOid) {
    return new ArrayList<>(snips(applicationOid).values());
  }

  public List<Snip> storageByHotness(int size) {
    return QueryKit.querySorted(storageAll(), hotnessComparator, size);
  }

  public List<Snip> storageByUser(final String login) {
    return QueryKit.querySorted(storageAll(), snip -> login.equals(snip.getCUser()), nameWithoutPathComparator);
  }

  public List<Snip> storageByDateSince(final Timestamp date) {
    return QueryKit.query(storageAll(), snip -> date.before(snip.getMTime()));
  }

  public List<Snip> storageByRecent(String applicationOid, int size) {
    return QueryKit.querySorted(storageAll(applicationOid), mTimeComparatorDesc, size);
  }

  public List<Snip> storageByComments(final Snip parent) {
    return QueryKit.querySorted(storageAll(), snip -> parent.getName().equalsIgnoreCase(snip.getCommentedName()), cTimeComparator);
  }

  public List<Snip> storageByParent(final Snip parent) {
    return QueryKit.query(storageAll(), snip -> parent.getName().equalsIgnoreCase(snip.getParentName()));
  }

  public List<Snip> storageByDateInName(final String nameSpace, final String start, final String end) {
    final String queryStart = nameSpace + "/" + start + "/";
    final String queryEnd = nameSpace + "/" + end + "/";
    List<Snip> blogWithParent = QueryKit.querySorted(storageAll(), snip -> {
      // Return all Snips with the parent matching like
      // 2001-01-12 ... and parent "start"
      String name = snip.getName();
      return (start.compareTo(name) <= 0 && end.compareTo(name) >= 0 && nameSpace.equals(snip.getParentName()));
    }, nameComparatorDesc);

    List<Snip> blogWithNameSpace = new ArrayList<>(Arrays.asList(match(queryStart, queryEnd)));
    blogWithNameSpace.sort(snipPostNameComparator);

    blogWithNameSpace.addAll(blogWithParent);
    return blogWithNameSpace;
  }
}
