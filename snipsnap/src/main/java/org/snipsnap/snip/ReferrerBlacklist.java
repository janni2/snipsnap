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
import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;

import java.net.MalformedURLException;
import java.net.URL;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Pages on other sites that link to a snip are shown there, spammers use that. The snip
 * <code>SnipSnap/blacklist/referrer</code> contains what is ignored, one entry in a line: the end of a host name or
 * <code>pattern:</code> and a regular expression for the whole address.
 *
 * @author Stephan J. Schmidt
 */
public class ReferrerBlacklist {
  private static final Logger LOG = LoggerFactory.getLogger(ReferrerBlacklist.class);

  private static final String NAME = "SnipSnap/blacklist/referrer";
  private static final String PATTERN = "pattern:";

  private record Entries(Timestamp modified, List<Predicate<URL>> entries) {
  }

  private static final Map<String, Entries> CACHE = new ConcurrentHashMap<>();

  /** Addresses without a dot in the host are refused too, they are only known in a local network. */
  public static boolean allows(String url) {
    try {
      URL address = new URL(url);
      return address.getHost().contains(".") && entries().stream().noneMatch(entry -> entry.test(address));
    } catch (MalformedURLException e) {
      LOG.debug("invalid referrer url '{}': {}", url, e.getMessage());
      return false;
    }
  }

  private static List<Predicate<URL>> entries() {
    Snip snip = Components.getComponent(SnipSpace.class).load(NAME);
    if (null == snip) {
      return List.of();
    }
    String applicationOid = (String) Application.get().getObject(Application.OID);
    Entries known = CACHE.get(applicationOid);
    if (null == known || !known.modified().equals(snip.getMTime())) {
      known = new Entries(snip.getMTime(), parse(snip.getContent()));
      CACHE.put(applicationOid, known);
    }
    return known.entries();
  }

  static List<Predicate<URL>> parse(String content) {
    List<Predicate<URL>> entries = new ArrayList<>();
    content.lines().map(String::trim).filter(line -> !line.isEmpty() && !line.startsWith("#")).forEach(line -> {
      if (line.toLowerCase().startsWith(PATTERN)) {
        try {
          Pattern pattern = Pattern.compile(line.substring(PATTERN.length()).trim(), Pattern.CASE_INSENSITIVE);
          entries.add(url -> pattern.matcher(url.toString()).matches());
        } catch (PatternSyntaxException e) {
          LOG.warn("ignoring '{}' in {}: {}", line, NAME, e.getDescription());
        }
      } else {
        entries.add(url -> url.getHost().toLowerCase().endsWith(line.toLowerCase()));
      }
    });
    return entries;
  }
}
