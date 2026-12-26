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

import org.snipsnap.feeder.Feeder;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpaceFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for feeds of recently changed snips.
 */
abstract class ChangesFeeder implements Feeder {
  private final static int CONSIDERED = 50;

  abstract boolean fits(Snip snip);

  public List<Snip> getFeed(int count) {
    List<Snip> snips = new ArrayList<>();
    for (Object changed : SnipSpaceFactory.getInstance().getChanged(CONSIDERED)) {
      if (snips.size() < count && fits((Snip) changed)) {
        snips.add((Snip) changed);
      }
    }
    return snips;
  }

  public Snip getContextSnip() {
    return SnipSpaceFactory.getInstance().load(Application.get().getConfiguration().getStartSnip());
  }

  static boolean isComment(Snip snip) {
    return snip.getName().startsWith("comment-");
  }
}
