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

package org.snipsnap.render;

import org.radeox.util.Encoder;
import org.snipsnap.api.app.Application;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The parameters pages can show with $name. Most of them are taken from the
 * request, so they must neither add HTML nor macros to the page.
 */
public class PageParameters {
  private final static Pattern MARKUP = Pattern.compile("[{}|\\\\$]");
  private final static Pattern ENTITY = Pattern.compile("&#([0-9]{1,5});");

  public static Map<String, Object> get() {
    Map<String, Object> escaped = new HashMap<>();
    Map<String, Object> parameters = Application.get().getParameters();
    if (null != parameters) {
      parameters.forEach((name, value) -> escaped.put(name, value instanceof String ? escape((String) value) : value));
    }
    return escaped;
  }

  static String escape(String value) {
    return MARKUP.matcher(Encoder.escape(value)).replaceAll(match -> Encoder.toEntity(match.group().charAt(0)));
  }

  /** The original text for macros which do not write it to the page. */
  public static String unescape(String value) {
    return ENTITY.matcher(value).replaceAll(
      match -> Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(match.group(1)))));
  }
}
