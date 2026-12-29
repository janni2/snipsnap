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

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.util.ResourceManager;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Helper class for dealing with snips
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class SnipUtil {
  public static String toDate(String dateString) {
    Configuration config = Application.get().getConfiguration();

    int index = dateString.lastIndexOf('/');
    if (index != -1) {
      dateString = dateString.substring(index+1);
    }
    try {
      // the format can also contain a time
      return DateTimeFormatter.ofPattern(config.getWeblogDateFormat(), ResourceManager.getLocale("i18n.messages"))
        .format(LocalDate.parse(dateString).atStartOfDay(ZoneId.systemDefault()));
    } catch (DateTimeException | IllegalArgumentException e) {
      return dateString;
    }
  }
}
