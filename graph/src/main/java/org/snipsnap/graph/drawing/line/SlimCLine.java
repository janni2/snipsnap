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
package org.snipsnap.graph.drawing.line;

import java.awt.*;
import java.awt.geom.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;

public class SlimCLine implements Line{

  public void drawLines(Node startNode,Node endNode,GraphRendererContext context){	
    Graphics2D g2 = context.getGraphics();  
    Line2D line;
    int xStart=endNode.getX();
    int yStart=endNode.getY()+endNode.getHeight()/2;
    int xEnd=startNode.getX();
    int yEnd=startNode.getY()+startNode.getHeight()/2;
      
    line = new Line2D.Double(xStart,yStart,xStart-4,yStart);
    g2.draw(line);
    line = new Line2D.Double(xStart-4,yStart,xEnd-4,yEnd);
    g2.draw(line);
    line = new Line2D.Double(xEnd-4,yEnd,xEnd,yEnd);
    g2.draw(line);
  }
}
