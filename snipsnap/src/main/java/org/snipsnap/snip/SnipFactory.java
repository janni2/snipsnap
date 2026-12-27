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

import org.snipsnap.interceptor.Aspects;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.user.Permissions;

import java.sql.Timestamp;


/**
 * Single point for creating Snips
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class SnipFactory {
  public static Snip createSnip(String name, String content) {
    return new SnipImpl(name, content);
  }

  /** A snip that has not been there yet, it belongs to the current user and application. */
  public static Snip createNewSnip(String name, String content) {
    String login = Application.get().getUser().getLogin();
    Timestamp now = new Timestamp(System.currentTimeMillis());

    Snip snip = createSnip(name, content);
    snip.setCTime(now);
    snip.setMTime(now);
    snip.setCUser(login);
    snip.setMUser(login);
    snip.setOUser(login);
    snip.setPermissions(new Permissions());
    snip.setBackLinks(new Links());
    snip.setSnipLinks(new Links());
    snip.setLabels(new Labels());
    snip.setAttachments(new Attachments());
    snip.setApplication((String) Application.get().getObject(Application.OID));
    return snip;
  }

  public static Snip wrap(Snip snip) {
    return (Snip) Aspects.wrap(snip);
  }
}
