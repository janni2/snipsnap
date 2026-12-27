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

import org.snipsnap.feeder.FeedEntry;
import org.snipsnap.feeder.Feeder;
import org.snipsnap.snip.Blog;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpaceFactory;

import java.util.List;

/**
 * The posts of a weblog.
 */
public class BlogFeeder implements Feeder {
  private final Blog blog;

  public BlogFeeder() {
    blog = SnipSpaceFactory.getInstance().getBlog();
  }

  public BlogFeeder(String blogName) {
    blog = SnipSpaceFactory.getInstance().getBlog(blogName);
  }

  public String getName() {
    return "blog";
  }

  public List<FeedEntry> getFeed(int count) {
    return blog.getPosts(count).stream().flatMap(post -> PostSplitter.split(post).stream()).limit(count).toList();
  }

  public Snip getContextSnip() {
    return blog.getSnip();
  }
}
