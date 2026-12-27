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

package org.snipsnap.api.render.context;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * What a page is rendered with.
 *
 * @author Stephan J. Schmidt
 */
public class SnipRenderContext {
  public static final String HTTP_REQUEST = "SnipRenderContext.request";
  public static final String HTTP_PARAMS = "SnipRenderContext.params";
  public static final String USER = "SnipRenderContext.user";
  public static final String SNIP = "SnipRenderContext.snip";
  public static final String VIEWED = "SnipRenderContext.viewed_snip";

  private final Snip snip;
  private final Map<String, Object> parameters;
  private Map<String, Object> attributes;

  /** @param parameters what pages can show with $name, escaped */
  public SnipRenderContext(Snip snip, Map<String, Object> parameters) {
    this.snip = snip;
    this.parameters = parameters;
  }

  /** The page that is rendered, or null. */
  public Snip getSnip() {
    return this.snip;
  }

  /** The parameters of the request, escaped. */
  public Map<String, Object> getParameters() {
    return parameters;
  }

  private void initAttributes() {
    attributes = new HashMap<>();
    attributes.put(SNIP, snip);
    attributes.put(USER, Application.get().getUser());
    attributes.put(VIEWED, Application.get().getParameters().get("viewed"));
    HttpServletRequest request = (HttpServletRequest)Application.get().getParameters().get("request");
    attributes.put(HTTP_REQUEST, request);
    attributes.put(HTTP_PARAMS, Application.get().getParameters());
  }

  public void setAttribute(String key, Object value) {
    if (null == attributes) {
      initAttributes();
    }
    attributes.put(key, value);
  }

  public Object getAttribute(Object key) {
    if (null == attributes) {
      initAttributes();
    }
    return attributes.get(key);
  }
}
