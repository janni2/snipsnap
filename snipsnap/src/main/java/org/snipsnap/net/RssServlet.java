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

package org.snipsnap.net;

import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndContentImpl;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndEntryImpl;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.feed.synd.SyndFeedImpl;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedOutput;
import org.snipsnap.container.Service;
import org.snipsnap.feeder.FeedEntry;
import org.snipsnap.feeder.Feeder;
import org.snipsnap.feeder.custom.BlogFeeder;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

/**
 * Feeds of weblogs and changes. Parameters are the type of the feed (see
 * Feeder), the weblog (snip), the format (version) and the number of entries (count).
 */
public class RssServlet extends HttpServlet {
  private final static int MAX_COUNT = 50;
  private final SnipSpace space;

  public RssServlet(SnipSpace space) {
    this.space = space;
  }

  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    String eTag = space.getETag();
    response.setHeader("ETag", eTag);
    if (eTag.equals(request.getHeader("If-None-Match"))) {
      response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
      return;
    }

    Feeder feeder = getFeeder(request.getParameter("type"));
    if (null == feeder) {
      String name = request.getParameter("snip");
      Snip weblog = null == name ? null : space.load(name);
      feeder = null != weblog && weblog.isWeblog() ? new BlogFeeder(space, weblog.getName()) : new BlogFeeder(space, null);
    }

    String format = getFormat(request.getParameter("version"));
    response.setContentType((format.startsWith("atom") ? "application/atom+xml" : "application/rss+xml") + "; charset=UTF-8");
    try {
      new SyndFeedOutput().output(createFeed(format, feeder, getCount(request)), response.getWriter());
    } catch (FeedException e) {
      throw new ServletException("unable to create feed", e);
    }
  }

  private static Feeder getFeeder(String type) {
    if (null != type && !"blog".equals(type)) {
      Iterator<Feeder> feeders = Service.providers(Feeder.class).iterator();
      while (feeders.hasNext()) {
        Feeder feeder = feeders.next();
        if (type.equals(feeder.getName())) {
          return feeder;
        }
      }
    }
    return null;
  }

  private static String getFormat(String version) {
    if (null != version) {
      String format = Character.isDigit(version.charAt(0)) ? "rss_" + version : version;
      if (new SyndFeedImpl().getSupportedFeedTypes().contains(format)) {
        return format;
      }
    }
    return "rss_2.0";
  }

  private static int getCount(HttpServletRequest request) {
    try {
      return Math.max(1, Math.min(MAX_COUNT, Integer.parseInt(request.getParameter("count"))));
    } catch (NumberFormatException e) {
      return 10;
    }
  }

  private static Date date(Instant time) {
    return time == null ? null : Date.from(time);
  }

  private static SyndFeed createFeed(String format, Feeder feeder, int count) {
    Configuration config = Application.get().getConfiguration();
    SyndFeed feed = new SyndFeedImpl();
    feed.setFeedType(format);
    feed.setTitle(config.getName());
    String link = config.getUrl("/space/" + feeder.getContextSnip().getNameEncoded());
    feed.setLink(link);
    feed.setUri(link);
    // required by RSS
    String tagline = config.getTagline();
    feed.setDescription(null == tagline || "".equals(tagline) ? config.getName() : tagline);
    feed.setLanguage(config.getLocale().getLanguage());

    List<SyndEntry> entries = new ArrayList<>();
    for (FeedEntry item : feeder.getFeed(count)) {
      Snip snip = item.snip();
      SyndEntry entry = new SyndEntryImpl();
      entry.setTitle(item.title());
      entry.setLink(config.getUrl("/space/" + item.path()));
      entry.setUri(entry.getLink());
      entry.setAuthor(snip.getCUser());
      entry.setPublishedDate(date(snip.getCTime()));
      entry.setUpdatedDate(date(snip.getMTime()));
      SyndContent description = new SyndContentImpl();
      description.setType("text/html");
      description.setValue(item.html());
      entry.setDescription(description);
      entries.add(entry);
    }
    feed.setEntries(entries);
    return feed;
  }
}
