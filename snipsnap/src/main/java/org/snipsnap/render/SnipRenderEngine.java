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

import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.MarkdownRenderEngine;
import org.radeox.macro.parameter.MacroParameter;
import org.radeox.util.Encoder;
import org.radeox.util.i18n.ResourceManager;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.render.context.SnipRenderContext;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.macro.parameter.SnipMacroParameter;
import org.snipsnap.user.AuthenticationService;

import java.text.MessageFormat;

/**
 * Tells the rendering what it has to know about SnipSnap: its pages, their links and their images.
 *
 * @author Stephan J. Schmidt
 */
public class SnipRenderEngine extends MarkdownRenderEngine {
  private static final String CALENDAR_PREFIX = "calendar-";

  private final SnipSpace space;
  private final AuthenticationService authService;

  public SnipRenderEngine(AuthenticationService authService, SnipSpace space) {
    this.space = space;
    this.authService = authService;
  }

  public String getName() {
    return "snipsnap";
  }

  @Override
  protected String link(String page, String text, String heading) {
    if (space.exists(page)) {
      return null == heading ? SnipLink.createLink(page, text)
          : SnipLink.appendLink(new StringBuffer(), page, text, heading).toString();
    }
    if (!authService.isAuthenticated(Application.get().getUser())) {
      return Encoder.escape(text);
    }
    String encodedSpace = Application.get().getConfiguration().getEncodedSpace();
    if (page.indexOf(encodedSpace.charAt(0)) == -1) {
      return SnipLink.appendCreateLink(new StringBuffer(), page).toString();
    }
    return "&#91;<span class=\"error\">illegal '" + encodedSpace + "' in " + Encoder.escape(page) + "</span>&#93;";
  }

  @Override
  protected String include(String page) {
    Snip snip = space.load(page);
    return null == snip ? null : snip.getContent();
  }

  /** Without a protocol it is an attachment, of this page or with the name of another page in front. */
  @Override
  protected String imageUrl(String address, RenderContext context) {
    if (address.matches("[A-Za-z][A-Za-z0-9+.-]*:.*|//.*")) {
      return Application.get().getConfiguration().allow(Configuration.APP_PERM_EXTERNALIMAGES) ? address : null;
    }
    int slash = address.lastIndexOf('/');
    Snip snip = ((SnipRenderContext) context).getSnip();
    if (address.isEmpty() || slash == 0 || slash == -1 && null == snip) {
      return address;
    }
    String page = slash == -1 ? snip.getNameEncoded() : SnipLink.encode(address.substring(0, slash));
    return SnipLink.getSpaceRoot() + "/" + page + "/" + address.substring(slash + 1);
  }

  @Override
  protected MacroParameter createParameter(RenderContext context) {
    return new SnipMacroParameter(context);
  }

  @Override
  public String render(String content, RenderContext context) {
    Snip snip = ((SnipRenderContext) context).getSnip();
    if (content.startsWith("BEGIN:VCALENDAR") && null != snip && snip.getName().startsWith(CALENDAR_PREFIX)) {
      return linkToCalendar(snip);
    }
    return super.render(content, context);
  }

  /** The data of a calendar is for programs, readers can subscribe to it. */
  private static String linkToCalendar(Snip snip) {
    String path = snip.getName().substring(CALENDAR_PREFIX.length());
    String file = path;
    if (null != snip.getParent()) {
      String parent = snip.getParent().getName();
      file = path.substring(parent.length() + 1);
      path = parent + "/" + file;
    }
    String url = Application.get().getConfiguration().getUrl("exec/ical/" + path);
    String link = "<a href=\"webcal" + Encoder.escapeAttribute(url.substring(url.indexOf(':'))) + "\">calendar "
        + Encoder.escape(file) + "</a>";
    return MessageFormat.format(ResourceManager.getString("i18n.messages", "filter.calendar.subscribe.to"), link);
  }
}
