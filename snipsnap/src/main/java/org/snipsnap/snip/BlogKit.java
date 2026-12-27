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

import java.sql.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper methods for blogs.
 *
 * @author stephan
 * @version $Id$
 */

public class BlogKit {
  private static final Pattern TITLE = Pattern.compile("1 (.*) \\{anchor:\\1\\}(\\r?\\n|$)");

  public static String getPostName() {
    Date date = new Date(new java.util.Date().getTime());
    return SnipUtil.toName(date);
  }

  public static String getContent(String title, String content) {
    return "1 " + title + " {anchor:" + title + "}\n" + content;
  }

  /** The title getContent() has put in front of the content, empty without one. */
  public static String getTitle(String content) {
    Matcher matcher = TITLE.matcher(content);
    return matcher.lookingAt() ? matcher.group(1) : "";
  }

  /** The content without the title getContent() has put in front of it. */
  public static String getText(String content) {
    Matcher matcher = TITLE.matcher(content);
    return matcher.lookingAt() ? content.substring(matcher.end()) : content;
  }
}