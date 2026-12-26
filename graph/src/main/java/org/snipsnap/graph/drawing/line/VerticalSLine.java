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

public class VerticalSLine implements Line{
  
  public void drawLines(Node startNode,Node endNode,GraphRendererContext context){
		int dY = ((PicInfo)context.getPicInfo()).getDBetweenRows();	
		Graphics2D g2 = context.getGraphics();	
	
    Line2D line;
    int xStart=endNode.getX()+endNode.getWidth()/2;
    int yStart=endNode.getY();
    int xEnd=startNode.getX()+startNode.getWidth()/2;
    int yEnd=endNode.getY()-dY;
          
    line = new Line2D.Double(xStart,yStart,xStart,yStart-dY/2);
    g2.draw(line);
    line = new Line2D.Double(xStart,yStart-dY/2,xEnd,yStart-dY/2);
    g2.draw(line);
    line = new Line2D.Double(xEnd,yEnd+dY/2, xEnd,yEnd);
    g2.draw(line);
    
    GeneralPath gp = new GeneralPath();
    gp.moveTo( xStart,yStart);
    gp.lineTo( xStart + 5,  yStart - 5);
    gp.lineTo( xStart - 5,  yStart - 5);
    g2.fill(gp);
  }
}
