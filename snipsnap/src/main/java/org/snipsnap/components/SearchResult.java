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

package org.snipsnap.components;

import java.util.Collections;
import java.util.List;

/**
 * The names of the best matching snips and the number of all matches.
 */
public class SearchResult {
  public final static SearchResult EMPTY = new SearchResult(Collections.emptyList(), 0);

  private final List<String> names;
  private final int count;

  public SearchResult(List<String> names, int count) {
    this.names = names;
    this.count = count;
  }

  public List<String> getNames() {
    return names;
  }

  public int getCount() {
    return count;
  }
}
