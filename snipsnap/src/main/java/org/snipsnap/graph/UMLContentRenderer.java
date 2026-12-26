/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2004 Fraunhofer Gesellschaft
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
package org.snipsnap.graph;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.graph.builder.StringUMLBuilder;
import org.snipsnap.graph.builder.UMLBuilder;
import org.snipsnap.graph.context.UMLRendererContext;
import org.snipsnap.graph.renderer.Renderer;
import org.snipsnap.graph.renderer.UMLGraphRenderer;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class UMLContentRenderer implements ContentRenderer {
  private static final Logger LOG = LoggerFactory.getLogger(UMLContentRenderer.class);

  private UMLGraphRenderer renderer = new UMLGraphRenderer();

  public String getName() {
    return "uml";
  }

  public Renderer getRenderer() {
    return null;
  }

  public void render(HttpServletRequest request, HttpServletResponse response, String content) throws IOException {
    response.setContentType("image/png");

    ServletOutputStream out = response.getOutputStream();
    UMLBuilder builder = new StringUMLBuilder(content);
    try {
      renderer.render(builder.build(), out, new UMLRendererContext());
    } catch (Exception e) {
      LOG.error("unable to draw the diagram", e);
    }
  }
}
