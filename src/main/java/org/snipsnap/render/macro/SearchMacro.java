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

package org.snipsnap.render.macro;

import org.radeox.macro.BaseMacro;
import org.radeox.macro.parameter.MacroParameter;
import org.radeox.util.i18n.ResourceManager;
import org.snipsnap.components.SearchResult;
import org.snipsnap.components.SearchService;
import org.snipsnap.render.PageParameters;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.snip.SnipLink;

import java.io.IOException;
import java.io.Writer;
import java.text.MessageFormat;
import java.util.Iterator;

/**
 * Lists the snips which contain the words given to the macro.
 *
 * @author Stephan J. Schmidt
 */
public class SearchMacro extends BaseMacro {
  private final SearchService searchService = (SearchService) Components.getComponent(SearchService.class);

  public String getName() {
    return "search";
  }

  public String getDescription() {
    return ResourceManager.getString("i18n.messages", "macro.search.description");
  }

  public String[] getParamDescription() {
    return ResourceManager.getString("i18n.messages", "macro.search.params").split(";");
  }

  public void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException {
    if (params.getLength() != 1 && params.getLength() != 2) {
      throw new IllegalArgumentException("Number of arguments does not match");
    }
    int maxHits = params.getLength() == 2 ? Integer.parseInt(params.get("1")) : 10;
    String words = params.get("0");
    write(writer, words, searchService.search(PageParameters.unescape(words), maxHits), "macro.search.title", "macro.search.notfound");
  }

  static void write(Writer writer, String words, SearchResult result, String title, String notFound) throws IOException {
    if (result.getCount() == 0) {
      writer.write(ResourceManager.getString("i18n.messages", notFound));
      return;
    }
    writer.write("<div class=\"list\"><div class=\"list-title\">");
    MessageFormat format = new MessageFormat(ResourceManager.getString("i18n.messages", title),
                                             ResourceManager.getLocale("i18n.messages"));
    writer.write(format.format(new Object[]{words, result.getCount()}));
    writer.write("</div><blockquote>");
    Iterator<String> names = result.getNames().iterator();
    while (names.hasNext()) {
      SnipLink.appendLink(writer, names.next());
      if (names.hasNext()) {
        writer.write(", ");
      }
    }
    writer.write("</blockquote></div>");
  }
}
