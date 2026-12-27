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

import java.util.List;

/**
 * Keeps snips permanently, for example in files. This is all a new storage has to know, the
 * {@link org.snipsnap.snip.storage.MemorySnipStorage} does the searching for it.
 *
 * @author Stephan J. Schmidt
 */
public interface SnipStorage {
  List<Snip> storageAll(String applicationOid);

  void storageStore(List<Snip> snips);

  void storageStore(Snip snip);

  Snip storageCreate(String name, String content);

  void storageRemove(Snip snip);
}
