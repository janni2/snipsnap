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

package org.snipsnap.versioning;

import java.util.List;


/**
 * Stores diffs from one source to another
 *
 * @author Stephan J. Schmidt
 */

public class ChangeInfo {
  public static final String MOVE = "MOVE";
  public static final String DELETE = "DELETE";
  public static final String INSERT = "INSERT";
  public static final String CHANGE = "CHANGE";

  private final String type;
  private final int from;
  private final int to;
  private final List<String> lines;
  private final int removed;

  /** @param removed how many of the lines are from the old text, the others are new */
  public ChangeInfo(String type, int from, int to, List<String> lines, int removed) {
    this.removed = removed;
    this.type = type;
    this.from = from;
    this.to = to;
    this.lines = lines;
  }

  public int getFrom() {
    return from;
  }

  public int getTo() {
    return to;
  }

  public String getType() {
    return type;
  }

  public List<String> getLines() {
    return lines;
  }

  public List<String> getOldLines() {
    return lines.subList(0, removed);
  }

  public List<String> getNewLines() {
    return lines.subList(removed, lines.size());
  }
}
