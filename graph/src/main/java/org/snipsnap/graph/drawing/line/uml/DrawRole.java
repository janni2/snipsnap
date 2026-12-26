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

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/* Draws the role text and the multiplicity of the association. 
 * For further explanations of the methods and variables see Aggregation.java.*/

public class DrawRole {
	
  private Graphics2D g2 ; 
  private int xMiddleStart,yMiddleStart,xMiddleEnd,yMiddleEnd,xMid;
  private int startY,endY;
  private int d3 = 5; 
  //(xText,yText): lower left corner of the role text
  //(xMult,yMult): lower left corner of the multiplicity text
  private int xText=0,yText=0,xMult=0,yMult=0,textBegin=0,multBegin=0;
  private String text, multi;
  
  public void drawText(UMLRendererContext umlContext,Connection con,  String direction){    
    setBegins(con); 
    setStartAndEndValues(con);
    drawTextAndMulti(umlContext, direction, con) ; 
  }

  private void drawTextAndMulti(UMLRendererContext umlContext,String direction,Connection con) {
    g2 = umlContext.getGraphics();  
    text = con.getRole();
    multi = con.getMultiplicity();
    UMLNode startNode = con.getStartNode();
    UMLNode endNode = con.getEndNode();
    Font font =((FontInfo)umlContext.getFontInfo()).getAttributesFont();
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);

    if(direction=="r")toTheRight(umlContext, startNode, endNode, fm);
    else if(direction=="l") toTheLeft(umlContext, startNode, endNode, fm);
    else if(direction=="b") toTheBottom(umlContext, startNode, endNode, fm);
    else if(direction=="t") toTheTop(umlContext, startNode, endNode, fm);
    g2.drawString(text,xText,yText);
    g2.drawString(multi,xMult,yMult);
  }

/*Sets the starting (x,y) of the current line and the ending (x,y) of the current line.*/
  private void setStartAndEndValues(Connection con) {
    UMLNode startNode = con.getStartNode();
    UMLNode endNode = con.getEndNode();
    xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
    yMiddleStart = startNode.getY()+startNode.getHeight()/2;
    xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
    yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;
    startY = yMiddleStart;
    endY = yMiddleEnd;
		
    if(yMiddleStart>yMiddleEnd){
	  startY = startNode.getY()+d3;
	  endY = endNode.getY()+endNode.getHeight()-d3;
    }
    if(yMiddleStart<yMiddleEnd){
	  startY = startNode.getY()+startNode.getHeight()-d3;
	  endY = endNode.getY()+d3;
    }  		
  }
 
  private void setBegins(Connection con) {
		UMLNode startNode = con.getStartNode();
		UMLNode endNode = con.getEndNode();
		ArrayList<Connection> assList = endNode.getAssociationList();
		for(int i = 0; i<assList.size();i++){
	      //If there exist an identical line of the current line in opposite direction and
		  if((assList.get(i)).getEndNode().getName().equals(startNode.getName())){
	      // if this identical line is not an association line, i.e. it has a rhombus or arrow at 
	      // its end (resp. at the starting point of the current line)
			 if(!((assList.get(i)).getClass().equals
			 	 (org.snipsnap.graph.graph.uml.Association.class))){ 
	      // the role text of the current line will start 10pt later, so that the text
	      // is not drawn on the rhombus or arrow. 
				textBegin=10;
			 }
		  }
		}     
	    // If the current line is not an association line, i.e. it has a rhombus or arrow
	    // at its end, the multiplicity text must start 10pts later, so that the text is 
	    // not drawn on the rhombus or arrow.
		if(!(con.getClass().equals(org.snipsnap.graph.graph.uml.Association.class))){ 
			multBegin = 10;
		}
  }

  private void toTheTop(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode,FontMetrics fm) {
		if(xMiddleStart==xMiddleEnd
		   &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
			 if(xMiddleStart<umlContext.getPicDim().getWidth()/2){
			   xText = xMiddleStart-startNode.getWidth()/2-2-fm.stringWidth(text)-textBegin;
			   yText = fm.getAscent()+2+yMiddleStart; 
			   xMult = xMiddleEnd-endNode.getWidth()/2-fm.stringWidth(multi)-2-multBegin;
			   yMult = -2+yMiddleEnd;    
			 }
			 else{
			   xText = xMiddleStart+startNode.getWidth()/2+4+textBegin;
			   yText = -2+yMiddleStart;   
			   xMult = xMiddleEnd+endNode.getWidth()/2+4+multBegin;
			   yMult = fm.getAscent()+2+yMiddleEnd;   
			 }
		
		}
		else{
		  xText = xMiddleStart+4;
		  yText = yMiddleStart-startNode.getHeight()/2-2-textBegin;
		  xMult = xMiddleEnd+2;
		  yMult = yMiddleEnd+endNode.getHeight()/2+fm.getAscent()+2+multBegin; 
		}           
  }

  private void toTheBottom(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode,FontMetrics fm) {
		if(xMiddleStart==xMiddleEnd
		   &&(Math.abs(yMiddleStart-yMiddleEnd))>umlContext.getPicDim().getHeight()/2){
		   if(xMiddleStart<umlContext.getPicDim().getWidth()/2){
			 xText = xMiddleStart-startNode.getWidth()/2-2-fm.stringWidth(text)-textBegin;
			 yText = fm.getAscent()+2+yMiddleStart; 
			 xMult = xMiddleEnd-endNode.getWidth()/2-fm.stringWidth(multi)-2-multBegin;
			 yMult = -2+yMiddleEnd;    
		   }
		   else{
			 xText = xMiddleStart+startNode.getWidth()/2+4+textBegin;
			 yText = -2+yMiddleStart;  
			 xMult = xMiddleEnd+endNode.getWidth()/2+4+multBegin;
			 yMult = fm.getAscent()+2+yMiddleEnd;   
		   }
		}
		else{
		  xText = xMiddleStart-fm.stringWidth(text)-2;
		  yText = yMiddleStart+startNode.getHeight()/2+2+fm.getAscent()+textBegin; 
		  xMult = xMiddleEnd-fm.stringWidth(multi)-2;
		  yMult = yMiddleEnd-endNode.getHeight()/2-2-multBegin;     
		}       
  }

  private void toTheLeft(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode,FontMetrics fm) {
		if(yMiddleStart==yMiddleEnd
		   &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
			 if(yMiddleStart<umlContext.getPicDim().getHeight()/2){
			   xText = xMiddleStart+4;
			   yText = yMiddleStart-startNode.getHeight()/2-2-textBegin;
			   xMult = xMiddleEnd-fm.stringWidth(multi)-2;
			   yMult = yMiddleEnd-endNode.getHeight()/2-2-multBegin;            
			 }
			 else{
			   xText = xMiddleStart-fm.stringWidth(text)-2;
			   yText = yMiddleStart+startNode.getHeight()/2+2+fm.getAscent()+textBegin; 
			   xMult = xMiddleEnd+2;
			   yMult = yMiddleEnd+endNode.getHeight()/2+fm.getAscent()+2+multBegin; 
			 }
		}
		else{
		  xText = xMiddleStart-startNode.getWidth()/2-2-fm.stringWidth(text)-textBegin;
		  yText = fm.getAscent()+2+startY; 
		  xMult = xMiddleEnd+endNode.getWidth()/2+4+multBegin;
		  yMult = fm.getAscent()+2+endY;  
		}  
  }

  private void toTheRight(UMLRendererContext umlContext,UMLNode startNode,UMLNode endNode,FontMetrics fm) {
		if(yMiddleStart==yMiddleEnd
		   &&(Math.abs(xMiddleStart-xMiddleEnd))>umlContext.getPicDim().getWidth()/2){
		  if(yMiddleStart<umlContext.getPicDim().getHeight()/2){
				 xText = xMiddleStart+4;
				 yText = yMiddleStart-startNode.getHeight()/2-2-textBegin;
				 xMult = xMiddleEnd-fm.stringWidth(multi)-2;
				 yMult = yMiddleEnd-endNode.getHeight()/2-2-multBegin;            
		   }
		   else{
				 xText = xMiddleStart-fm.stringWidth(text)-2;
				 yText = yMiddleStart+startNode.getHeight()/2+2+fm.getAscent()+textBegin; 
				 xMult = xMiddleEnd+2;
				 yMult = yMiddleEnd+endNode.getHeight()/2+fm.getAscent()+2+multBegin; 
		   }
		}
		else{
		  xText = xMiddleStart+startNode.getWidth()/2+4+textBegin;
		  yText = -2+startY;   
		  xMult = xMiddleEnd-endNode.getWidth()/2-fm.stringWidth(multi)-2-multBegin;
		  yMult = -2+endY;    
		}
  }
}
