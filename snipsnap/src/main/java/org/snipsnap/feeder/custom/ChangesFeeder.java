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

package org.snipsnap.feeder.custom;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.feeder.FeedEntry;
import org.snipsnap.feeder.Feeder;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;

import java.util.List;

/**
 * Base class for feeds of recently changed snips.
 */
abstract class ChangesFeeder implements Feeder {
  private final static int CONSIDERED = 50;

  private final SnipSpace space;
  private final Configuration config;

  ChangesFeeder(SnipSpace space, Configuration config) {
    this.config = config;
    this.space = space;
  }

  abstract boolean fits(Snip snip);

  public List<FeedEntry> getFeed(int count) {
    return space.getChanged(CONSIDERED).stream()
      .filter(this::fits).limit(count).map(FeedEntry::of).toList();
  }

  public Snip getContextSnip() {
    return space.load(config.getStartSnip());
  }

  static boolean isComment(Snip snip) {
    return snip.getName().startsWith("comment-");
  }
}
