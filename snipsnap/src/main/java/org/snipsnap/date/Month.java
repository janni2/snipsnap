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
package org.snipsnap.date;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.snip.SnipSpaceFactory;
import org.radeox.util.i18n.ResourceManager;

import java.text.DateFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.Calendar;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Object that generates a View of the month
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class Month {
  private final DateFormatSymbols names = new DateFormatSymbols(ResourceManager.getLocale("i18n.messages"));

  public static String toKey(Calendar calendar) {
    return toKey(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
  }

  public static String toKey(int year, int month, int day) {
    return "%d-%02d-%02d".formatted(year, month, day);
  }

  /** The names of the posts in this month, like start/2004-08-01/1 or 2004-08-01 for old ones. */
  private static Set<String> getPosts(SnipSpace space, String weblog, YearMonth month) {
    String start = toKey(month.getYear(), month.getMonthValue(), 1);
    String end = toKey(month.getYear(), month.getMonthValue(), 31);
    return space.getByDate(weblog, start, end).stream().map(Snip::getName).collect(Collectors.toSet());
  }

  public String getView(boolean navigation) {
    LocalDate today = LocalDate.now();
    return getView(today.getMonthValue(), today.getYear(), navigation);
  }

  /** @param navigation whether there are links to the previous and the next month */
  public String getView(int monthNumber, int year, boolean navigation) {
    if (monthNumber < 1 || monthNumber > 12) {
      throw new IllegalArgumentException("Month " + monthNumber + " bad, must be 1-12");
    }
    YearMonth month = YearMonth.of(year, monthNumber);

    Application app = Application.get();
    Configuration config = app.getConfiguration();
    Snip viewedSnip = (Snip) app.getParameters().get("viewed");
    String viewed = viewedSnip != null ? viewedSnip.getName() : config.getStartSnip();
    String weblog = (String) app.getParameters().get("weblog");
    if (weblog == null) {
      weblog = viewedSnip != null && viewedSnip.isWeblog() ? viewedSnip.getName() : config.getStartSnip();
    }
    SnipSpace space = SnipSpaceFactory.getInstance();

    StringBuilder view = new StringBuilder();
    view.append("<div class=\"calendar\"><table summary=\"");
    view.append(ResourceManager.getString("i18n.messages", "month.summary"));
    view.append("\"><caption>");
    if (navigation) {
      view.append(link(viewed, viewed, month.minusMonths(1), "<")).append(" ");
    }
    view.append(names.getMonths()[monthNumber - 1]).append(" ").append(year).append(" ");
    if (navigation) {
      view.append(link(viewed, viewed, month.plusMonths(1), ">"));
    }
    if (viewedSnip != null && !weblog.equals(config.getStartSnip())) {
      view.append(" (").append(space.load(weblog).getLink()).append(")");
    }
    view.append("</caption>");

    // the language alone does not say what the first day of a week is
    WeekFields week = WeekFields.of(config.getLocale());
    view.append(getHeader(week));
    view.append("<tr>");
    int column = month.atDay(1).get(week.dayOfWeek()) - 1;
    view.append("<td></td>".repeat(column));

    Set<String> posts = getPosts(space, weblog, month);
    for (int number = 1; number <= month.lengthOfMonth(); number++) {
      if (column == 7) {
        view.append("</tr><tr>");
        column = 0;
      }
      String day = String.valueOf(number);
      String oldPost = toKey(year, monthNumber, number);
      String post = weblog + "/" + oldPost + "/1";
      if (posts.contains(post)) {
        day = link(post, viewed, month, day);
      } else if (posts.contains(oldPost)) {
        day = link(oldPost, viewed, month, day);
      }
      if (month.atDay(number).equals(LocalDate.now())) {
        day = "<span class=\"today\">" + day + "</span>";
      }
      view.append("<td>").append(day).append("</td>");
      column++;
    }
    return view.append("</tr></table></div>").toString();
  }

  private String getHeader(WeekFields week) {
    StringBuilder header = new StringBuilder("<tr>");
    for (int i = 0; i < 7; i++) {
      // these names start with Sunday at 1
      int day = week.getFirstDayOfWeek().plus(i).getValue() % 7 + 1;
      header.append("<th abbr=\"").append(names.getWeekdays()[day]).append("\">");
      header.append(names.getShortWeekdays()[day]).append("</th>");
    }
    return header.append("</tr>").toString();
  }

  /** @param calendar the snip and the month whose calendar is shown there */
  private static String link(String snip, String calendar, YearMonth month, String view) {
    String target = SnipLink.encode(snip) + "?calsnip=" + SnipLink.encode(calendar)
      + "&amp;calmonth=" + month.getMonthValue() + "&amp;calyear=" + month.getYear();
    return SnipLink.appendLinkWithRoot(new StringBuffer(), SnipLink.getSpaceRoot(), target, view).toString();
  }
}
