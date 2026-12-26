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

package org.snipsnap.snip.storage.query;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Kit which applies Queries to Lists
 *
 * @author stephan
 * @version $Id$
 */
public class QueryKit {
  public static <T> List<T> querySorted(List<T> list, Comparator<? super T> c, int size) {
    List<T> result = new ArrayList<>(list);
    result.sort(c);
    return first(result, size);
  }

  public static <T> List<T> querySorted(List<T> list, Predicate<? super T> query, Comparator<? super T> c) {
    List<T> result = query(list, query);
    result.sort(c);
    return result;
  }

  public static <T> List<T> querySorted(List<T> list, Predicate<? super T> query, Comparator<? super T> c, int size) {
    return first(querySorted(list, query, c), size);
  }

  public static <T> List<T> query(List<T> list, Predicate<? super T> query) {
    List<T> result = new ArrayList<>();
    for (T object : list) {
      if (query.test(object)) {
        result.add(object);
      }
    }
    return result;
  }

  private static <T> List<T> first(List<T> list, int size) {
    return list.subList(0, Math.min(size, list.size()));
  }
}
