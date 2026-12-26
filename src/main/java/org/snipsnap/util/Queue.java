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

import org.radeox.util.logging.Logger;
import org.snipsnap.api.snip.Snip;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

/**
 * Queue implementation for Snips.
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class Queue {
  private LinkedList<Snip> queue;
  private int size;

  public Queue() {
    this(100);
  }

  public Queue(int size) {
    this.size = size;
    queue = new LinkedList<>();
  }

  public void fill(List<Snip> list) {
    queue.clear();
    queue.addAll(list);
  }

  public org.snipsnap.api.snip.Snip add(Snip snip) {
    Logger.debug("Adding snip="+snip);
    Logger.debug("Class="+snip.getClass());
    Iterator<org.snipsnap.api.snip.Snip> iterator = queue.iterator();
    while (iterator.hasNext()) {
      org.snipsnap.api.snip.Snip snip1 = iterator.next();
    }
    // Queue already contains object, so remove it
    if (queue.contains(snip)) {
      //Logger.debug("Removing.");
      queue.remove(snip);
    }

    // Queue is full, drop last item
    if (queue.size() == size) {
      queue.removeLast();
    }
    queue.addFirst(snip);
    return snip;
  }

  public void remove(org.snipsnap.api.snip.Snip snip) {
    queue.remove(snip);
  }

  public List<Snip> get() {
    return queue;
  }

  public List<Snip> get(int count) {
    count = Math.min(count, queue.size());
    return queue.subList(0, count);
  }

}
