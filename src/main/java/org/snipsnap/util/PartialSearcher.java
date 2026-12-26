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

import org.snipsnap.api.snip.Snip;

import java.util.*;

/**
 * Implements a partial search wrapper around a hashmap
 *
 * This file is based on code from Jack Shirazi which
 * was public domain. Thanks. http://www.javaperformancetuning.com
 *
 * credit Jack Shirazi
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class PartialSearcher implements Map<String, Snip> {
  private final Map<String, Snip> hash = new HashMap<>();
  private String[] sortedArray;

  public PartialSearcher() {
    createSortedArray();
  }

  public Snip[] match(String s) {
     return match(s, s + '\uFFFF');
  }

  public org.snipsnap.api.snip.Snip[] match(String start, String end) {
    int startIdx = binarySearch(sortedArray, start, 0, sortedArray.length - 1);
    int endIdx = binarySearch(sortedArray, end, 0, sortedArray.length - 1);

    org.snipsnap.api.snip.Snip[] objs = new org.snipsnap.api.snip.Snip[endIdx - startIdx];
    for (int i = startIdx; i < endIdx; i++) {
      objs[i - startIdx] = hash.get(sortedArray[i]);
    }
    return objs;
  }

  public void createSortedArray() {
    sortedArray = hash.keySet().toArray(new String[0]);
    Arrays.sort(sortedArray);
  }

  public static int binarySearch(String[] arr, String elem, int fromIndex, int toIndex) {
    int mid,cmp;
    while (fromIndex <= toIndex) {
     mid = (fromIndex + toIndex) / 2;
      if ((cmp = arr[mid].compareTo(elem)) < 0) {
        fromIndex = mid + 1;
      } else if (cmp > 0) {
        toIndex = mid - 1;
      } else {
        return mid;
      }
    }
    return fromIndex;
  }

  public int size() {
    return hash.size();
  }

  public boolean isEmpty() {
    return hash.isEmpty();
  }

  public boolean containsKey(Object o) {
    return hash.containsKey(o);
  }

  public boolean containsValue(Object o) {
    return hash.containsValue(o);
  }

  public Snip get(Object o) {
    return hash.get(o);
  }

  public Snip put(String o, Snip o1) {
    Snip object = hash.put(o,o1);
    createSortedArray();
    return object;
  }

  public Snip remove(Object o) {
    Snip object = hash.remove(o);
    createSortedArray();
    return object;
  }

  public void putAll(Map<? extends String, ? extends Snip> map) {
    hash.putAll(map);
    createSortedArray();
  }

  public void clear() {
    hash.clear();
    createSortedArray();
  }

  public Set<String> keySet() {
    return hash.keySet();
  }

  public Collection<Snip> values() {
    return hash.values();
  }

  public Set<Entry<String, Snip>> entrySet() {
    return hash.entrySet();
  }
}
