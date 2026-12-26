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

public class HorizontalSLine implements Line{
 
  private int dyAtStartNode = 15; //the horizontal lines start 15px under the top of each rectangle
  private int dyAtEndNode = 15;
  
  public void setDYStart(int dy){
    this.dyAtStartNode=dy;  
  }
  
  public void setDYEnd(int dy){
    this.dyAtEndNode=dy;
  }
  
  public int getDYStart(){
    return dyAtStartNode;  
  }
  
  public int getDYEnd(){
    return dyAtEndNode;
  }
  
  public void drawLines(Node startNode,Node endNode, GraphRendererContext context) {   
  	
		int dX = ((PicInfo)context.getPicInfo()).getDBetweenRows();   
		Graphics2D g2 = context.getGraphics();
    lineLeftWithArrow(g2, endNode,dX);
    verticalLines(g2,startNode, endNode,dX); 
    lineRight(g2, startNode,endNode,dX);
  }

	private void lineRight(Graphics2D g2, Node startNode,Node endNode, int distanceX) { 
    int recWid = startNode.getWidth();
    int xStart = startNode.getX() + recWid;
    int yStart = startNode.getY() + dyAtStartNode;
    int xEnd = endNode.getX() - distanceX / 2;
    int yEnd = startNode.getY() + dyAtStartNode;
    drawLine(g2, xStart, yStart, xEnd, yEnd);
	}

	private void verticalLines(Graphics2D g2,Node startNode, Node endNode,int distanceX) {
	  //int index = startNode.getChildrenList().indexOf(endNode) + 1;
	  //if (index > 1) {
	    int xStart = endNode.getX() - distanceX / 2;
	    int yStart = endNode.getY() + dyAtEndNode;
	    int xEnd = endNode.getX() - distanceX / 2;
	    int yEnd = startNode.getY() + dyAtStartNode;
	    drawLine(g2, xStart, yStart, xEnd, yEnd);
	  //}
	}

	private void lineLeftWithArrow(Graphics2D g2,Node node, int distanceX) {
	  int xStart = node.getX();
	  int yStart = node.getY() + dyAtEndNode;
	  int xEnd = node.getX() - distanceX / 2;
	  int yEnd = node.getY() + dyAtEndNode;
	  drawLine(g2, xStart, yStart, xEnd, yEnd);
	  GeneralPath gp = new GeneralPath();
	  gp.moveTo(xStart, yStart);
	  gp.lineTo(xStart - 7, yStart - 3);
	  gp.lineTo(xStart - 7, yStart + 3);
	  g2.fill(gp);
	}
	
	


  private void drawLine(Graphics2D g2, double xStart, double yStart, double xEnd, double yEnd) {
    Line2D line = new Line2D.Double(xStart, yStart, xEnd, yEnd);
  //  g2.setStroke(new BasicStroke(2.f));
    g2.draw(line);
    //g2.setStroke(new BasicStroke(1.f));
  }
}
