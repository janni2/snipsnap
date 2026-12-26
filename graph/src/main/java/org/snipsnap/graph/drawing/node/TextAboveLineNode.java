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

public class TextAboveLineNode extends BaseDrawNode {
  
  public TextAboveLineNode(Node node, GraphRendererContext context) {
    super(node, context);
  }

  /**
   * Draws a node without rectangle
   *
   * @param g2
   * @param xvalue
   * @param yvalue
   */
  public void draw(Graphics2D g2/*, int xvalue, int yvalue*/) {
    FontInfo info = (FontInfo) context.getFontInfo();
    Font font = info.getFont();
    FontMetrics fm = g2.getFontMetrics(font);
    int recWid = node.getWidth();
    int recHei = node.getHeight();
    int x = node.getX();
    int y = node.getY();
    int stringLen = fm.stringWidth(node.getName());
    int k = 2;
    if (recWid - 8 >= stringLen) k = 2; else k = 3;
    int dy = k * fm.getAscent() - fm.getDescent();
    int a = node.getNameAttributes().size();
    dy = dy + a * (fm.getAscent() + (int) (0.5 * fm.getDescent()));
		RoundRectangle2D rect =
				new RoundRectangle2D.Double(x, y + recHei / 2 - dy -3, recWid, dy+3,dy*0.8,dy*0.8);
    String colorString = node.getAttribute("background");
    Color color = getColor(colorString);
    if(color!=null) g2.setColor(color);
    else g2.setColor(Color.white);
	  g2.fill(rect);
		g2.setColor(Color.black);
    //g2.draw(rect);//
		drawText(g2, x, y+ recHei / 2 - dy - 3/*, recWid*/);
  }
}