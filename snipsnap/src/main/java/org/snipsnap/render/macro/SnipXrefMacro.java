/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2004 Stephan J. Schmidt, Matthias L. Jugel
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
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.app.Application;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.components.SearchResult;
import org.snipsnap.components.SearchService;

import java.io.IOException;
import java.io.Writer;
import java.text.MessageFormat;

/*
 * Macro for xref searches in SnipSnap. The macro
 * displays the snips reference to the snip for the input string.
 *
 * @author Mario Ivankovits
 * @version $Id$
 */

public class SnipXrefMacro extends BaseMacro {
  private final SearchService searchService;
  private final SnipSpace space;
  private final AuthenticationService authentication;

  public SnipXrefMacro(SearchService searchService, SnipSpace space, AuthenticationService authentication) {
    this.searchService = searchService;
    this.space = space;
    this.authentication = authentication;
  }

  public String getName() {
    return "snip-xref";
  }

  public String[] getParamDescription() {
    return ResourceManager.getString("i18n.messages", "macro.snipxref.params").split(";");
  }

  public String getDescription() {
    return ResourceManager.getString("i18n.messages", "macro.snipxref.description");
  }

  public void execute(Writer writer, MacroParameter params)
    throws IllegalArgumentException, IOException {

    if (params.getLength() == 1 || params.getLength() == 2) {
      int maxHits = 10;
      if (params.getLength() == 2) {
        maxHits = Integer.parseInt(params.get("1"));
      }
      String searchString = params.get("0");

      SearchResult result = searchService.search("reference:\"" + searchString.replace('"', ' ') + "\"", maxHits);
      SearchMacro.write(writer, searchString, result, "macro.snipxref.title", "macro.search.notfound");

      if (searchString != null && searchString.length() > 0 &&
        !space.exists(searchString) &&
        authentication.isAuthenticated(Application.get().getUser())) {
        MessageFormat mf = new MessageFormat(ResourceManager.getString("i18n.messages", "macro.snipxref.norefs"));
        writer.write("<p>");
        writer.write(mf.format(searchString));
        writer.write("</p>");
      }

      return;
    } else {
      throw new IllegalArgumentException("Number of arguments does not match");
    }
  }
}
