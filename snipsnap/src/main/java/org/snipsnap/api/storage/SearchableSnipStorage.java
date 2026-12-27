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

package org.snipsnap.api.storage;

import org.snipsnap.api.snip.Snip;

import java.sql.Timestamp;
import java.util.List;

/**
 * Finds snips as well. Everything without an oid is about the current application.
 */
public interface SearchableSnipStorage extends SnipStorage {
  Snip storageLoad(String name);

  int storageCount();

  List<Snip> storageAll();

  /** Snips whose name starts with the pattern, upper and lower case are the same. */
  Snip[] match(String pattern);

  Snip[] match(String start, String end);

  List<Snip> storageByHotness(int size);

  /** Snips which this user created. */
  List<Snip> storageByUser(String login);

  List<Snip> storageByDateSince(Timestamp date);

  List<Snip> storageByRecent(String applicationOid, int size);

  List<Snip> storageByComments(Snip parent);

  List<Snip> storageByParent(Snip parent);

  List<Snip> storageByDateInName(String nameSpace, String start, String end);
}
