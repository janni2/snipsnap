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


import org.radeox.api.engine.RenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.container.Components;
import org.snipsnap.api.label.Label;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.render.context.SnipRenderContext;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.render.PageParameters;

/**
 * SnipFormatter supplies some methods for handling Snip Content.
 *
 * @author stephan
 * @version $Id$
 */
public class SnipFormatter {
  private static final Logger LOG = LoggerFactory.getLogger(SnipFormatter.class);

  /** Formats the content the way the snip wants it, a label can ask for plain text. */
  public static String toXML(Snip snip, String content) {
    return render(getEngine(snip), snip, content);
  }

  /** Formats something that belongs to the snip, but is always wiki text, like a comment. */
  public static String wikiToXML(Snip snip, String content) {
    return render(getDefaultEngine(), snip, content);
  }

  private static String render(RenderEngine engine, Snip snip, String content) {
    RenderContext context = new SnipRenderContext(snip, Components.getComponent(SnipSpace.class));
    context.setParameters(PageParameters.get());
    return engine.render(content, context);
  }

  private static RenderEngine getEngine(Snip snip) {
    Labels labels = null == snip ? null : snip.getLabels();
    Label label = null == labels ? null : labels.getLabel("RenderEngine");
    if (null == label || Components.DEFAULT_ENGINE.equals(label.getValue())) {
      return getDefaultEngine();
    }
    try {
      return (RenderEngine) Components.getComponent(Class.forName(label.getValue()));
    } catch (ClassNotFoundException e) {
      LOG.error("unknown render engine", e);
      return getDefaultEngine();
    }
  }

  private static RenderEngine getDefaultEngine() {
    return (RenderEngine) Components.getComponent(Components.DEFAULT_ENGINE);
  }
}
