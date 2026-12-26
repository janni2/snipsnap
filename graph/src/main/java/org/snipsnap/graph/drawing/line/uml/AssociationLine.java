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

/* Draws a simple line. First the main line is paint from the source node till
 * d1 pts away from the destination node. Then the line of length d1 is paint.
 * For further explanations of the methods and variables see Aggregation.java.*/

public class AssociationLine  extends BaseUMLLine {
  private int d1 = 14; //length of the short line
  private int d3 = 5;
  private int xMiddleStart,yMiddleStart,xMiddleEnd,yMiddleEnd,endY;
	
  public void drawLines(UMLRendererContext umlContext, Connection con, String direction){    
    UMLNode startNode = con.getStartNode();
    UMLNode endNode = con.getEndNode();  
    Graphics2D g2 = umlContext.getGraphics();
    drawMainLine(umlContext,con,direction);
		new DrawRole().drawText(umlContext,con,direction);
      
    xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
    yMiddleStart = startNode.getY()+startNode.getHeight()/2;
    xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
    yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;
    endY = yMiddleEnd;
    
    Line2D line = new Line2D.Double(0,0,0,0);      
    if(direction=="r") line = toTheRight(umlContext, startNode, endNode);
    else if(direction=="l")line = toTheLeft(umlContext, startNode, endNode);
    else if(direction=="b")line = toTheBottom(umlContext, startNode, endNode);
    else if(direction=="t")line = toTheTop(umlContext, startNode, endNode); 
    g2.draw(line);
  }

  private Line2D toTheTop(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
		Line2D line;
		if(xMiddleStart==xMiddleEnd
		   &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
		   line = drawLongLineVertical(umlContext, endNode);
		}
		else{
		  line = new Line2D.Double(xMiddleEnd,yMiddleEnd+endNode.getHeight()/2,
		      xMiddleEnd,yMiddleEnd+endNode.getHeight()/2+d1); 
		}
		return line;
  }


  private Line2D toTheBottom(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
		Line2D line;
	    if(xMiddleStart==xMiddleEnd
	     &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
			line = drawLongLineVertical(umlContext, endNode);
		}
		else{
		   line = new Line2D.Double(xMiddleEnd,yMiddleEnd-endNode.getHeight()/2,
		        xMiddleEnd,yMiddleEnd-endNode.getHeight()/2-d1); 
		}
		return line;
  }
  
  private Line2D toTheRight(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {		
		Line2D line;
		if(yMiddleStart==yMiddleEnd
		  &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
		  line = drawLongLineHorizontal(umlContext, endNode);
		}
		else{
	      int endY = yMiddleEnd;
	      if(yMiddleStart>yMiddleEnd) endY = endNode.getY()+endNode.getHeight()-d3;
	      if(yMiddleStart<yMiddleEnd) endY = endNode.getY()+d3;
		  line = new Line2D.Double(xMiddleEnd-endNode.getWidth()/2-d1,
		  endY,xMiddleEnd-endNode.getWidth()/2,endY); 
		}
		return line;
  }

  private Line2D toTheLeft(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode) {
		Line2D line;
		if(yMiddleStart==yMiddleEnd
		  &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
		  line = drawLongLineHorizontal(umlContext, endNode);
		}
		else{
	      int endY = yMiddleEnd;
	      if(yMiddleStart>yMiddleEnd) endY = endNode.getY()+endNode.getHeight()-d3;
	      if(yMiddleStart<yMiddleEnd) endY = endNode.getY()+d3;
		  line = new Line2D.Double(xMiddleEnd+endNode.getWidth()/2+d1,
			  endY,xMiddleEnd+endNode.getWidth()/2,endY); 
		}
		return line;
  }

  private Line2D drawLongLineHorizontal(UMLRendererContext umlContext,UMLNode endNode) {
		Line2D line;
   	if(yMiddleStart<umlContext.getPicDim().getHeight()/2){
      line = new Line2D.Double(xMiddleEnd,yMiddleEnd-endNode.getHeight()/2,
             xMiddleEnd,yMiddleEnd-endNode.getHeight()/2-d1);
   	}
   	else{
      line = new Line2D.Double(xMiddleEnd,yMiddleEnd+endNode.getHeight()/2,
          xMiddleEnd,yMiddleEnd+endNode.getHeight()/2+d1); 
   	} 
		return line;
  }
  
  private Line2D drawLongLineVertical(UMLRendererContext umlContext,UMLNode endNode) {
	Line2D line;
	if(xMiddleStart<umlContext.getPicDim().getWidth()/2){          
	 line = new Line2D.Double(xMiddleEnd-endNode.getWidth()/2-d1,
		   yMiddleEnd,xMiddleEnd-endNode.getWidth()/2,yMiddleEnd); 
	}
	else{
	 line = new Line2D.Double(xMiddleEnd+endNode.getWidth()/2+d1,
		 yMiddleEnd,xMiddleEnd+endNode.getWidth()/2,yMiddleEnd); 
	}
	return line;
  }
}
