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
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.user.User;

import jakarta.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * Stores Access information for a snip like viewCount, backLinks, ...
 *
 * @author stephan
 * @version $Id$
 */

public class Access {
  private Links backLinks, snipLinks;
  private int viewCount = 0;

  // DO NOT store snip in Acess this creates problems with Aspects
  public void handle(String snipName, HttpServletRequest request, ReferrerBlacklist blacklist) {
    User user = Application.get().getUser();
    if (!user.isNonUser()) {
      incViewCount();

      String referrer = request.getHeader("REFERER");
      if (null != referrer) {
        String domain = Application.get().getConfiguration().getUrl();
        if (referrer.startsWith(domain)) {
          int index = referrer.indexOf("/space/");
          // Does the referrer point to a snip ?
          // Forget otherwise (e.g. "/exec/login.jsp")
          if (index != -1) {
            String url = referrer.substring(index + "/space/".length());
            // without parameters, anchor and session
            url = url.replaceFirst("([?#]|;jsessionid).*", "");
            String name = SnipLink.decode(url);

            if (!Application.get().getConfiguration().getStartSnip().equals(name)
                    && !snipName.equals(name)) {
              snipLinks.addLink(name);
            }
          }
        } else {
          // do not count localhosts, single hosts and ignored urls. Will
          // not find local network IPs and MacOS X
          // hosts like megid.local
          if (blacklist.allows(referrer)) {
            backLinks.addLink(referrer);
          }
        }
      }
    }
  }

  public void addLink(String url) {
    snipLinks.addLink(url);
  }

  public Links getBackLinks() {
    return backLinks;
  }

  public void setBackLinks(Links backLinks) {
    this.backLinks = backLinks;
  }

  public Links getSnipLinks() {
    return snipLinks;
  }

  public void setSnipLinks(Links snipLinks) {
    this.snipLinks = snipLinks;
  }

  public int getViewCount() {
    return viewCount;
  }

  public void setViewCount(int viewCount) {
    this.viewCount = viewCount;
  }

  public int incViewCount() {
    return ++this.viewCount;
  }
}
