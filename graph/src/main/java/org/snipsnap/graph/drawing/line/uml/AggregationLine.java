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

/*Draws a line with a unfilled rhombus at its end. */

public class AggregationLine extends BaseUMLLine {
  
  protected GeneralPath gpRhombus = new GeneralPath();
  private int d1 = 7; //half length of the diagonal of the rhombus
  private int d2 = 5; //half length of the other diagonal of the rhombus
  //If there are more than one line at one side of the node, the second and third line
  //(i.e. the rhombus) is paint d3 pts below the top line resp. d3 pts above the bottom line.
  private int d3 = 5;
  //(xMiddleStart,yMiddleStart): centre of the source node
  private int xMiddleStart,yMiddleStart,xMiddleEnd,yMiddleEnd;
  
  public void drawLines(UMLRendererContext umlContext , Connection con, String direction){   
   UMLNode startNode = con.getStartNode();
   UMLNode endNode = con.getEndNode();
   Graphics2D g2 = umlContext.getGraphics();
   drawMainLine(umlContext,con,direction); 
   new DrawRole().drawText(umlContext,con,direction);
    
   xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
   yMiddleStart = startNode.getY()+startNode.getHeight()/2;
   xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
   yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;     
   
   if(direction=="r")toTheRight(umlContext, startNode, endNode);
   else if(direction=="l")toTheLeft(umlContext, startNode, endNode);
   else if(direction=="b")toTheBottom(umlContext, startNode, endNode);
   else if(direction=="t")toTheTop(umlContext, startNode, endNode);
   g2.draw(gpRhombus);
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
		if(yMiddleStart==yMiddleEnd &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
			drawLongLineHorizontal(umlContext, endNode);
		}
		else{
		   int endY = yMiddleEnd;
		   if(yMiddleStart>yMiddleEnd)endY = endNode.getY()+endNode.getHeight()-d3;
		   if(yMiddleStart<yMiddleEnd) endY = endNode.getY()+d3;
		   left(endNode, endY);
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
	   if(yMiddleStart<yMiddleEnd) endY = endNode.getY()+d3;
	   right(endNode, endY);    
	 }
  }
  
  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  //  -- node
  // | 
  // |   node
  // |
  //  -- node  
  private void drawLongLineVertical(UMLRendererContext umlContext,UMLNode endNode) {
	 if(xMiddleStart<umlContext.getPicDim().getWidth()/2){          
		right(endNode,yMiddleEnd);    
	 }
	 else{
		left(endNode,yMiddleEnd); 
	 }    
   }

  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  //  _______________
  //  |             |
  // node  node   node 
  private void drawLongLineHorizontal(UMLRendererContext umlContext,UMLNode endNode) {
	 if(yMiddleStart<umlContext.getPicDim().getHeight()/2){
		 bottom(endNode);	      
	 }
     else{
	     top(endNode);
	 }
  }

/*Draws the rhombus at the end of line.*/
  private void top(UMLNode endNode) {
	 gpRhombus.moveTo(xMiddleEnd-d2,yMiddleEnd+endNode.getHeight()/2+d1);
	 gpRhombus.lineTo(xMiddleEnd,yMiddleEnd+endNode.getHeight()/2);
	 gpRhombus.lineTo(xMiddleEnd+d2,yMiddleEnd+endNode.getHeight()/2+d1);           
	 gpRhombus.lineTo(xMiddleEnd,yMiddleEnd+endNode.getHeight()/2+2*d1);
	 gpRhombus.lineTo(xMiddleEnd-d2,yMiddleEnd+endNode.getHeight()/2+d1);
  }

  private void bottom(UMLNode endNode) {
	 gpRhombus.moveTo(xMiddleEnd-d2,yMiddleEnd-endNode.getHeight()/2-d1);
	 gpRhombus.lineTo(xMiddleEnd,yMiddleEnd-endNode.getHeight()/2);
	 gpRhombus.lineTo(xMiddleEnd+d2,yMiddleEnd-endNode.getHeight()/2-d1);            
	 gpRhombus.lineTo(xMiddleEnd,yMiddleEnd-endNode.getHeight()/2-2*d1);
	 gpRhombus.lineTo(xMiddleEnd-d2,yMiddleEnd-endNode.getHeight()/2-d1);
  }

  
  private void left(UMLNode endNode, int endY) {
	 gpRhombus.moveTo(xMiddleEnd+endNode.getWidth()/2+d1,endY-d2);
	 gpRhombus.lineTo(xMiddleEnd+endNode.getWidth()/2,endY);
	 gpRhombus.lineTo(xMiddleEnd+endNode.getWidth()/2+d1,endY+d2);
	 gpRhombus.lineTo(xMiddleEnd+endNode.getWidth()/2+2*d1,endY);
	 gpRhombus.lineTo(xMiddleEnd+endNode.getWidth()/2+d1,endY-d2);
  }

  private void right(UMLNode endNode, int endY) {
	gpRhombus.moveTo(xMiddleEnd-endNode.getWidth()/2-d1,endY-d2);
	gpRhombus.lineTo(xMiddleEnd-endNode.getWidth()/2,endY);
	gpRhombus.lineTo(xMiddleEnd-endNode.getWidth()/2-d1,endY+d2);
	gpRhombus.lineTo(xMiddleEnd-endNode.getWidth()/2-2*d1,endY);
	gpRhombus.lineTo(xMiddleEnd-endNode.getWidth()/2-d1,endY-d2);   
  }
}
