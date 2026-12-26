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
package org.snipsnap.graph.drawing.node;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;

import java.awt.*;
import java.awt.geom.*;

public class BoxNode extends BaseDrawNode {
  public BoxNode(Node node,GraphRendererContext context) {
    super(node,  context);
  }

  public void draw(Graphics2D g2) {
    
    int x = node.getX();
    int y = node.getY();
    int width = node.getWidth();
    int height = node.getHeight();
    
    Rectangle2D rect = new Rectangle2D.Double(x,y,width,height);
    String colorString = node.getAttribute("background");
    Color color = getColor(colorString);
    if (color != null)
      g2.setColor(color);
    else
      g2.setColor(Color.white);
    g2.fill(rect);
    g2.setColor(Color.black);
    g2.draw(rect);
    g2.setColor(Color.white);

    // Draw the text
    drawText(g2, x, y);
  }
}