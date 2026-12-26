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

package org.snipsnap.util;

import org.snipsnap.api.app.Application;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Wrapper for a Map which knows about different applications
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class ApplicationAwareMap<T> {
  private final Map<String, T> values = new HashMap<>();
  private final Supplier<? extends T> initial;

  /**
   * @param initial creates the object of an application when it is needed for the first time
   */
  public ApplicationAwareMap(Supplier<? extends T> initial) {
    this.initial = initial;
  }

  /** The object of the current application. */
  public T get() {
    return get((String) Application.get().getObject(Application.OID));
  }

  public synchronized T get(String applicationOid) {
    // not computeIfAbsent, creating the object may need this map again
    T value = values.get(applicationOid);
    if (null == value) {
      value = initial.get();
      values.put(applicationOid, value);
    }
    return value;
  }

  /** The objects of all applications. */
  public synchronized List<T> getAll() {
    return new ArrayList<>(values.values());
  }
}
