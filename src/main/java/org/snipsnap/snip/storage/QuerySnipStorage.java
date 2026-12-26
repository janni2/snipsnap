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

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.SnipStorage;
import org.snipsnap.snip.SnipPostNameComparator;
import org.snipsnap.snip.storage.query.QueryKit;

import java.sql.Timestamp;
import java.util.Comparator;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;

/**
 * Wrapper with finders for in-memory searching. Can
 * be used with JDBC...Storage when all Snips are
 * kept in memory (via MemorySnipStorage).
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class QuerySnipStorage implements SnipStorage {
  static final Comparator<Snip> nameWithoutPathComparator =
    Comparator.comparing(snip -> snip.getName().substring(snip.getName().lastIndexOf('/') + 1));

  private static final Comparator<Snip> snipPostNameComparator = new SnipPostNameComparator();
  private static final Comparator<Snip> nameComparatorDesc = Comparator.comparing(Snip::getName).reversed();
  private static final Comparator<Snip> mTimeComparatorDesc = Comparator.comparing(Snip::getMTime).reversed();
  private static final Comparator<Snip> cTimeComparator = Comparator.comparing(Snip::getCTime);
  private static final Comparator<Snip> hotnessComparator =
    Comparator.comparingInt((Snip snip) -> snip.getAccess().getViewCount()).reversed();

  //@TODO replace with dynamic proxy.
  private SnipStorage storage;

  public QuerySnipStorage(SnipStorage storage) {
    this.storage = storage;
  }

  // Basic manipulation methods Load,Store,Create,Remove
  public Snip[] match(String pattern) {
    return storage.match(pattern);
  }

  public Snip[] match(String start, String end) {
    return storage.match(start, end);
  }

  public Snip storageLoad(String name) {
    return storage.storageLoad(name);
  }

  public void storageStore(Snip snip) {
    storage.storageStore(snip);
  }

  public void storageStore(List<Snip> snips) {
    storage.storageStore(snips);
  }

  public Snip storageCreate(String name, String content) {
    return storage.storageCreate(name, content);
  }

  public void storageRemove(org.snipsnap.api.snip.Snip snip) {
    storage.storageRemove(snip);
  }

  // Finder methods
  public int storageCount() {
    return storage.storageAll().size();
  }

  public List<Snip> storageAll() {
    return storage.storageAll();
  }

  public List<Snip> storageAll(String applicationOid) {
    return storage.storageAll(applicationOid);
  }


  public List<Snip> storageByHotness(int size) {
    return QueryKit.querySorted(storage.storageAll(), hotnessComparator, size);
  }

  public List<Snip> storageByUser(final String login) {
    return QueryKit.querySorted(storage.storageAll(), snip -> login.equals(snip.getCUser()), nameWithoutPathComparator);
  }

  public List<Snip> storageByDateSince(final Timestamp date) {
    return QueryKit.query(storage.storageAll(), snip -> date.before(snip.getMTime()));
  }

  public List<Snip> storageByRecent(String applicationOid, int size) {
    return QueryKit.querySorted(storage.storageAll(applicationOid),
        mTimeComparatorDesc, size);
  }

  public List<Snip> storageByRecent(int size) {
    return QueryKit.querySorted(storage.storageAll(),
        mTimeComparatorDesc, size);
  }

  public List<Snip> storageByComments(final Snip parent) {
    return QueryKit.querySorted(storage.storageAll(), snip -> parent == snip.getCommentedSnip(), cTimeComparator);
  }

  public List<Snip> storageByParent(final Snip parent) {
    return QueryKit.query(storage.storageAll(), snip -> parent == snip.getParent());
  }

  public List<Snip> storageByParentNameOrder(final Snip parent, int count) {

    List<Snip> list = QueryKit.querySorted(storage.storageAll(), snip -> parent == snip.getParent(), nameComparatorDesc, count);
    return list;
  }

  public List<Snip> storageByParentModifiedOrder(Snip parent, int count) {
    List<Snip> result = storageByParent(parent);
    result.sort(mTimeComparatorDesc);
    return result.subList(0, Math.min(count, result.size()));
  }

  public List<Snip> storageByDateInName(final String nameSpace, final String start, final String end) {
    final String queryStart = nameSpace + "/" + start + "/";
    final String queryEnd = nameSpace + "/" + end + "/";
    List<Snip> blogWithParent = QueryKit.querySorted(storage.storageAll(), snip -> {
      // Return all Snips with the parent matching like
      // 2001-01-12 ... and parent "start"
      String name = snip.getName();
      Snip parent = snip.getParent();
      return (start.compareTo(name) <= 0 && end.compareTo(name) >= 0 &&
          null != parent && nameSpace.equals(parent.getName()));
    }, nameComparatorDesc);

    List<Snip> blogWithNameSpace = new ArrayList<>(Arrays.asList(match(queryStart, queryEnd)));
    blogWithNameSpace.sort(snipPostNameComparator);


    blogWithNameSpace.addAll(blogWithParent);
    return blogWithNameSpace;
  }
}
