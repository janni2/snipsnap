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

import java.awt.Graphics2D;
import java.awt.geom.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;

public class LLine implements Line{
 
  public void drawLines(Node startNode, Node endNode,GraphRendererContext context) {  
		lineLeftWithArrow(startNode,endNode, context);
    verticalLines(startNode,endNode,context);
  }
  
	private void verticalLines(Node startNode, Node endNode,GraphRendererContext context) {
		int distanceY = ((PicInfo)context.getPicInfo()).getDSameRow();
		Graphics2D g2 = context.getGraphics();
		int recHei = endNode.getHeight();
		int index = startNode.getChildrenList().indexOf(endNode) + 1;
		if (index > 1) {
			int xStart = endNode.getX() - (int) (0.25 * startNode.getWidth());
		  int yStart = endNode.getY() + recHei / 2;
		  int xEnd = endNode.getX() - (int) (0.25 * startNode.getWidth());
		  int yEnd = startNode.getY()+endNode.getHeight() + recHei / 2;
		  drawLine(g2, xStart, yStart, xEnd, yEnd);
		}
		if (index == 1) {
		  int xStart = endNode.getX() - (int) (0.25 * startNode.getWidth());
		  int yStart =  endNode.getY() + recHei / 2;
		  int xEnd = endNode.getX() - (int) (0.25 * startNode.getWidth());
		  int yEnd =  endNode.getY() - distanceY;
		  drawLine(g2, xStart, yStart, xEnd, yEnd);
	  }
	}
	
	private void lineLeftWithArrow(Node startNode, Node endNode, GraphRendererContext context) {
		Graphics2D g2 = context.getGraphics();
		int recHei = endNode.getHeight();
	  int xStart = endNode.getX();
	  int yStart =  endNode.getY() + recHei / 2;
	  int xEnd = endNode.getX() - (int) (0.25 * startNode.getWidth());
	  int yEnd =  endNode.getY() + recHei / 2;
	  drawLine(g2, xStart, yStart, xEnd, yEnd);
	  GeneralPath gp = new GeneralPath();
	  gp.moveTo(xStart, yStart);
	  gp.lineTo(xStart - 5, yStart - 5);
	  gp.lineTo(xStart - 5, yStart + 5);
	  g2.fill(gp);
	}


  private void drawLine(Graphics2D g2, double xStart, double yStart, double xEnd, double yEnd) {
    Line2D line = new Line2D.Double(xStart, yStart, xEnd, yEnd);
    g2.draw(line);
  }
}
