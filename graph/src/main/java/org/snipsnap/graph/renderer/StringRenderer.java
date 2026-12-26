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
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Iterator;
import java.util.List;

import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.graph.Graph;
import org.snipsnap.graph.graph.Node;
import org.snipsnap.graph.graph.TreeNode;

public class StringRenderer implements Renderer {

  public int getKind() {
    return -1;
  }

  public void render(Graph graph, OutputStream out, RendererContext context) throws IOException {
    Writer writer = new OutputStreamWriter(out);
    writer.write("( ");
    render(graph.getRoot(), writer);
    writer.write(") ");
    writer.flush();
  }

  private void render(Node node, Writer writer) throws IOException {
    if (null == node) return;

    List<Node> children = node.getChildrenList();

    writer.write(node.getName());

    Iterator<String> iterator = node.getAttributeList().iterator();
    while (iterator.hasNext()) {
      writer.write(" [" + iterator.next() + "] ");
    }

    // second toString all children nodes
    if (children != null) {
      Iterator<Node> it = children.iterator();
      while (it.hasNext()) {
        TreeNode child = (TreeNode) it.next();
        writer.write(" (");
        render(child, writer);
        writer.write(") ");
      }
    }
  }
}
