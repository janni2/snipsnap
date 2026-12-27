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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.util.ResourceManager;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;

import java.io.IOException;
import java.io.Writer;

/*
 * Macro that displays the hottest snips, currently the most viewed.
 *
 * @author stephan
 * @version $Id$
 */

public class HotSnipMacro extends Macro {
  private static final Logger LOG = LoggerFactory.getLogger(HotSnipMacro.class);

  private final SnipSpace space;

  public HotSnipMacro(SnipSpace space) {
    this.space = space;
  }

  public String[] getParamDescription() {
    return ResourceManager.getString("i18n.messages", "macro.hotsnip.params").split(";");
  }

  public String getName() {
    return "snips-by-hotness";
  }

  public String getDescription() {
    return ResourceManager.getString("i18n.messages", "macro.hotsnip.description");
  }

  public void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException {
    if (params.getLength() > 1) {
      throw new IllegalArgumentException("Number of arguments does not match");
    }
    int length = 10;
    if (params.getLength() == 1) {
      try {
        length = Integer.parseInt(params.get("0"));
      } catch (NumberFormatException e) {
        LOG.warn("illegal parameter count='{}'", params.get("0"));
      }
    }
    writer.write("<div class=\"list\"><div class=\"list-title\">");
    writer.write(ResourceManager.getString("i18n.messages", "macro.hotsnip.viewed"));
    writer.write("</div><ul>");
    for (Snip hotSnip : space.getHot(length)) {
      writer.write("<li><span class=\"count\">" + hotSnip.getViewCount() + "</span><span class=\"content\">");
      SnipLink.appendLink(writer, hotSnip);
      writer.write("</span></li>");
    }
    writer.write("</ul></div>");
  }
}
