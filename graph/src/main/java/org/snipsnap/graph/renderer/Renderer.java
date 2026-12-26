/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2003 Fraunhofer Gesellschaft
 * Fraunhofer Institute Computer Architecture and Software Technology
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
package org.snipsnap.graph.renderer;

import java.io.IOException;
import java.io.OutputStream;

import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.graph.Graph;

public interface Renderer {
  public final static int HORIZONTAL_RENDERER = 2;
  public final static int VERTICAL_RENDERER = 0;
  public final static int MINDMAP_RENDERER = 1;
  public final static int EXPLORER_RENDERER = 3;

  public void render(Graph graph, OutputStream out, RendererContext context) throws IOException;
  
}
