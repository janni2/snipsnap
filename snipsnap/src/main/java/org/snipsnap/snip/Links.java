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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Links and how often they were used, for example <code>http://www.example.com/:3|http://example.org/:1</code>.
 * The text is only read when somebody wants to know something about the links.
 *
 * @author Stephan J. Schmidt
 */
public class Links implements Iterable<String> {
  private static final Logger LOG = LoggerFactory.getLogger(Links.class);

  // null if the links were changed
  private String text;
  // null until it is needed
  private Map<String, Integer> counts;

  public Links() {
    this("");
  }

  public Links(String links) {
    text = links;
  }

  public synchronized int getSize() {
    return counts().size();
  }

  public synchronized void addLink(String url) {
    counts().merge(url, 1, Integer::sum);
    text = null;
  }

  /** Returns whether there were such links. */
  public synchronized boolean removeIf(Predicate<String> condition) {
    boolean removed = counts().keySet().removeIf(condition);
    if (removed) {
      text = null;
    }
    return removed;
  }

  /** The most used link is the first one. */
  public synchronized Iterator<String> iterator() {
    List<String> urls = new ArrayList<>(counts().keySet());
    urls.sort(Comparator.comparing(counts::get, Comparator.reverseOrder()));
    return urls.iterator();
  }

  /** Returns -1 if there is no such link. */
  public synchronized int getIntCount(String url) {
    return counts().getOrDefault(url, -1);
  }

  private Map<String, Integer> counts() {
    if (null == counts) {
      counts = new HashMap<>();
      for (String link : null == text ? new String[0] : text.split("\\|")) {
        // the address contains colons too
        int end = link.lastIndexOf(':');
        if (end > 0 && link.chars().noneMatch(c -> c < 0x20 && c != '\n' && c != '\r' && c != '\t')) {
          counts.put(link.substring(0, end), number(link.substring(end + 1)));
        } else if (!link.isEmpty()) {
          LOG.warn("ignoring the link '{}'", link.replaceAll("\\p{Cntrl}", " "));
          text = null;
        }
      }
    }
    return counts;
  }

  private static int number(String count) {
    try {
      return Integer.parseInt(count);
    } catch (NumberFormatException e) {
      return 1;
    }
  }

  public synchronized String toString() {
    if (null == text) {
      text = counts().entrySet().stream().map(link -> link.getKey() + ":" + link.getValue()).collect(Collectors.joining("|"));
    }
    return text;
  }
}
