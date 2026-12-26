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
 
package org.snipsnap.graph.drawing.line.uml;

import java.awt.*;
import java.awt.geom.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/* Draws a line with a arrow at its end.
 * For further explanations of the methods and variables see Aggregation.java.*/
public class DirectedAssociationLine  extends AssociationLine {
  
  private int xMiddleStart,yMiddleStart,xMiddleEnd,yMiddleEnd;
  private int d1 = 7; //half width of the arrow
  private int d2 = 5; //length of the arrow
  private int d3 = 5;
  private GeneralPath gpArrow = new GeneralPath();    
  
  public void drawLines(UMLRendererContext umlContext, Connection con, String direction){   
    super.drawLines(umlContext,con,direction);   
    Graphics2D g2 = umlContext.getGraphics();
    UMLNode startNode = con.getStartNode();
    UMLNode endNode = con.getEndNode();
    xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
    yMiddleStart = startNode.getY()+startNode.getHeight()/2;
    xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
    yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;
     
    if(direction=="r") toTheRight(umlContext, startNode, endNode);
    else if(direction=="l")toTheLeft(umlContext, startNode, endNode);
    else if(direction=="b")toTheBottom(umlContext, startNode, endNode);
    else if(direction=="t")toTheTop(umlContext, startNode, endNode);
    g2.draw(gpArrow);
  }

  private void toTheTop(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
		if(xMiddleStart==xMiddleEnd
		   &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
			drawLongLineVertical(umlContext, endNode);
		}
		else{
	    	top(endNode);
		}
  }

  private void toTheBottom(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
		if(xMiddleStart==xMiddleEnd
		    &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
	      drawLongLineVertical(umlContext, endNode);
		}
		else{
	      bottom(endNode);
		}
  }

  private void toTheLeft(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
	 if(yMiddleStart==yMiddleEnd
	    &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
	    drawLongLineHorizontal(umlContext, endNode);
	 }
	 else{
		int endY = yMiddleEnd; //end-y-value of the line 
		if(yMiddleStart>yMiddleEnd)endY = endNode.getY()+endNode.getHeight()-d3;
		if(yMiddleStart<yMiddleEnd)endY = endNode.getY()+d3;
    	left(endNode,endY);
	 }
  }


  private void toTheRight(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
	 if(yMiddleStart==yMiddleEnd
	    &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
        drawLongLineHorizontal(umlContext, endNode);
	 }
	 else{
	   int endY = yMiddleEnd; 
	   if(yMiddleStart>yMiddleEnd)endY = endNode.getY()+endNode.getHeight()-d3;
	   if(yMiddleStart<yMiddleEnd)endY = endNode.getY()+d3;
       right(endNode, endY);
	 }
  }

  private void drawLongLineHorizontal(UMLRendererContext umlContext, UMLNode endNode) {
    if(yMiddleStart<umlContext.getPicDim().getHeight()/2){
      bottom(endNode);
    }
    else{
      top(endNode);
    }
  }
  
  private void drawLongLineVertical(UMLRendererContext umlContext, UMLNode endNode) {
	if(xMiddleStart<umlContext.getPicDim().getWidth()/2){          
	  right(endNode,yMiddleEnd);
	}
	else{
	  left(endNode,yMiddleEnd);
	}
  }

/*Draws the arrow at the end of the line.*/  
  private void bottom(UMLNode endNode) {
    gpArrow.moveTo(xMiddleEnd-d2,yMiddleEnd-endNode.getHeight()/2-d1);
		gpArrow.lineTo(xMiddleEnd,yMiddleEnd-endNode.getHeight()/2);
		gpArrow.lineTo(xMiddleEnd+d2,yMiddleEnd-endNode.getHeight()/2-d1);
  }

  private void top(UMLNode endNode) {
		gpArrow.moveTo(xMiddleEnd-d2,yMiddleEnd+endNode.getHeight()/2+d1);
		gpArrow.lineTo(xMiddleEnd,yMiddleEnd+endNode.getHeight()/2);
		gpArrow.lineTo(xMiddleEnd+d2,yMiddleEnd+endNode.getHeight()/2+d1);
  }

  private void left(UMLNode endNode, int endY) {
    gpArrow.moveTo(xMiddleEnd+endNode.getWidth()/2+d1,-d2+endY);
		gpArrow.lineTo(xMiddleEnd+endNode.getWidth()/2,endY);
		gpArrow.lineTo(xMiddleEnd+endNode.getWidth()/2+d1,d2+endY);
  }

  private void right(UMLNode endNode, int endY) {
     gpArrow.moveTo(xMiddleEnd-endNode.getWidth()/2-d1,-d2+endY);
     gpArrow.lineTo(xMiddleEnd-endNode.getWidth()/2,endY);
     gpArrow.lineTo(xMiddleEnd-endNode.getWidth()/2-d1,d2+endY);
  } 
}
