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
import java.util.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.graph.uml.*;


/* Draws a line from the source node till d1 pts away from the destination node.
 * The last d1 pts are not paint, because there is drawn then a triangle, rhombus, arrow
 * or a simple short line depending on the kind of the connection line. */
 
public abstract class BaseUMLLine implements UMLLine{
  private Graphics2D g2 ; 
  //(xMiddleStart,yMiddleStart): centre of the source node
  private int xMiddleStart,yMiddleStart,xMiddleEnd,yMiddleEnd;
  private int startY; //yvalue of the startpoint of the line 
  private int endY; //yvalue of the endpoint of the line 
  private int picWid;
  private int picHei;
  private int dxHalf; //half distance between two nodes in x direction 
  
  public abstract void drawLines(UMLRendererContext umlContext,Connection con, String direction);
  
  public void drawMainLine(UMLRendererContext umlContext, Connection con, String direction){ 
  	picWid=umlContext.getPicDim().getWidth();
  	picHei=umlContext.getPicDim().getHeight();
	  dxHalf = ((PicInfoUML)umlContext.getPicInfo()).getDx()/2-5;
	  g2 = umlContext.getGraphics();   
    UMLNode endNode = con.getEndNode();
    UMLNode startNode = con.getStartNode(); 
    int begin = 0;
    ArrayList<Connection> assList = endNode.getAssociationList();
    for(int i = 0; i<assList.size();i++){
      //If there exist an identical line of the current line in opposite direction,
      if((assList.get(i)).getEndNode().getName().equals(startNode.getName())){
        // the current line will start 14pt later, so that there is space for a possible 
        // rhombus or arrow of the opposite line. 
        begin=14;
      }
   }  
    xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
    yMiddleStart = startNode.getY()+startNode.getHeight()/2;
    xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
    yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;
    startY = yMiddleStart; 
    endY = yMiddleEnd;

    //If there are more than one line at one side of the node, the second and third line
    //is paint d3 pts below the top line resp. d3 pts above the bottom line.
    int d3 = 5; 
    if(yMiddleStart>yMiddleEnd){
      startY = startNode.getY()+d3;
      endY = endNode.getY()+endNode.getHeight()-d3;
    }
    if(yMiddleStart<yMiddleEnd){
      startY = startNode.getY()+startNode.getHeight()-d3;
      endY = endNode.getY()+d3;
    }
    
    if(direction=="r") toTheRight(startNode,endNode,begin);   
    else if(direction=="l") toTheLeft(startNode, endNode,begin);    
    else if(direction=="b") toTheBottom(startNode, endNode,begin);   
    else if(direction=="t") toTheTop(startNode, endNode,begin);
  }

/*The next methods draws the line depending on the direction.*/
  private void toTheTop(Node startNode, Node endNode,  int begin) {
    if(xMiddleStart==xMiddleEnd
       &&(Math.abs(yMiddleStart-yMiddleEnd))>picHei/2){
         if(xMiddleStart<picWid/2)drawLeftSideLine(startNode, endNode, begin);
         else drawRightSideLine(startNode, endNode, begin);
    }
    else{       
      GeneralPath gpLine= new GeneralPath();
      Line2D line;
      line = new Line2D.Double(startNode.getX()+ startNode.getWidth()/2,startNode.getY()-begin,
      endNode.getX()+ endNode.getWidth()/2,endNode.getY()+ endNode.getHeight()+14);
      gpLine.append(line,true);
      g2.draw(gpLine);     
    }
  }

  private void toTheBottom(Node startNode, Node endNode,int begin) {
    if(xMiddleStart==xMiddleEnd
       &&(Math.abs(yMiddleStart-yMiddleEnd))>picHei/2){
         if(xMiddleStart<picWid/2) drawLeftSideLine(startNode, endNode, begin);
         else drawRightSideLine(startNode, endNode, begin);
    }
    else{
      GeneralPath gpLine= new GeneralPath();
      Line2D line;
      line = new Line2D.Double(startNode.getX()+ startNode.getWidth()/2,
      												 startNode.getY()+startNode.getHeight()+begin,
      endNode.getX()+ endNode.getWidth()/2,endNode.getY()-14);
      gpLine.append(line,true);
      g2.draw(gpLine);     
    }
  }

  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  //  -- node
  // | 
  // |   node
  // |
  //  -- node  
  private void drawLeftSideLine(Node startNode, Node endNode, int begin) {
     GeneralPath gpLine= new GeneralPath();
     Line2D line;
     line = new Line2D.Double(xMiddleStart-startNode.getWidth()/2-begin,yMiddleStart,
                              25,yMiddleStart);
     gpLine.append(line,true);
     line = new Line2D.Double(25,yMiddleStart,
                              25,yMiddleEnd);
     gpLine.append(line,true);
     line = new Line2D.Double(25,yMiddleEnd,
                              xMiddleEnd-endNode.getWidth()/2-14,yMiddleEnd);
     gpLine.append(line,true);
     g2.draw(gpLine);   
  }
 
  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  //  node --
  //         |
  //  node   |
  //         |
  //  node --   
  private void drawRightSideLine(Node startNode, Node endNode, int begin) {
     GeneralPath gpLine= new GeneralPath();
     Line2D line;
     line = new Line2D.Double(xMiddleStart+startNode.getWidth()/2+begin,yMiddleStart,
                              picWid-25,yMiddleStart);
     gpLine.append(line,true);
     line = new Line2D.Double(picWid-25,yMiddleStart,
															picWid-25,yMiddleEnd);
     gpLine.append(line,true);
     line = new Line2D.Double(picWid-25,yMiddleEnd,
                              xMiddleEnd+endNode.getWidth()/2+14,yMiddleEnd);
     gpLine.append(line,true);
     g2.draw(gpLine);   
  }

  private void toTheLeft(Node startNode, Node endNode,  int begin) {
    if(yMiddleStart==yMiddleEnd
	    &&(Math.abs(xMiddleStart-xMiddleEnd))>picWid/2){
       if(yMiddleStart<picHei/2) drawAboveLine(startNode, endNode, begin);
       else drawBottomLine(startNode, endNode, begin);
     }
     else{
       //If the nodes are not on same height, they are paint as a step (three lines). 
       //If the nodes are on same height, the three lines fuse to a straight line. 
       GeneralPath gpLine= new GeneralPath();
       Line2D line;
       line = new Line2D.Double(xMiddleStart-startNode.getWidth()/2-begin,startY,
	   														xMiddleStart-startNode.getWidth()/2-dxHalf,startY);
       gpLine.append(line,true);
       line = new Line2D.Double(xMiddleStart-startNode.getWidth()/2-dxHalf,startY,
       												  xMiddleEnd+endNode.getWidth()/2+dxHalf,endY);
       gpLine.append(line,true);
       line = new Line2D.Double(xMiddleEnd+endNode.getWidth()/2+dxHalf,endY,
                                xMiddleEnd+endNode.getWidth()/2+14,endY);
       gpLine.append(line,true);
       g2.draw(gpLine);   
     }  
  }

  private void toTheRight(Node startNode, Node endNode, int begin) {
    if(yMiddleStart==yMiddleEnd
       &&(Math.abs(xMiddleStart-xMiddleEnd))>picWid/2){
         if(yMiddleStart<picHei/2) drawAboveLine(startNode, endNode, begin);
         else drawBottomLine(startNode, endNode, begin);
         
    }
    else{
      //If the nodes are not on same height, they are paint as a step (three lines). 
      //If the nodes are on same height, the three lines fuse to a straight line. 
      GeneralPath gpLine= new GeneralPath();
      Line2D line;
      line = new Line2D.Double(startNode.getX()+startNode.getWidth()+begin,startY,
      												 xMiddleStart+startNode.getWidth()/2+dxHalf,startY);
      gpLine.append(line,true);
      line = new Line2D.Double(xMiddleStart+startNode.getWidth()/2+dxHalf,startY,
      												 xMiddleEnd-endNode.getWidth()/2-dxHalf,endY);
      gpLine.append(line,true);
      line = new Line2D.Double(xMiddleEnd-endNode.getWidth()/2-dxHalf,endY,
      												 endNode.getX()-14,endY);
      gpLine.append(line,true); 
      g2.draw(gpLine);     
    }
  }
 
  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  //  _______________
  //  |             |
  // node  node   node  
  private void drawAboveLine(Node startNode, Node endNode, int begin) {
     GeneralPath gpLine= new GeneralPath();
     Line2D line;
     line = new Line2D.Double(xMiddleStart,yMiddleStart-startNode.getHeight()/2-begin,
                              xMiddleStart,25);//yMiddleStart-maxNodeHeight/2-30
     gpLine.append(line,true);
     line = new Line2D.Double(xMiddleStart,25,
                              xMiddleEnd,25);
     gpLine.append(line,true);
     line = new Line2D.Double(xMiddleEnd,25,
                             xMiddleEnd,yMiddleEnd-endNode.getHeight()/2-14);
     gpLine.append(line,true); 
     g2.draw(gpLine); 
  }
 

  //if two not neighbouring nodes are connected by an intermediate node passing outside line
  // node  node   node   
  //  |             |
  //   -------------  
  private void drawBottomLine(Node startNode, Node endNode, int begin) {
     GeneralPath gpLine= new GeneralPath();
     Line2D line;
     line = new Line2D.Double(xMiddleStart,yMiddleStart+startNode.getHeight()/2+begin,
                              xMiddleStart,picHei-25);
     gpLine.append(line,true);
     line = new Line2D.Double(xMiddleStart,picHei-25,
                              xMiddleEnd,picHei-25);
     gpLine.append(line,true);
     line = new Line2D.Double(xMiddleEnd,picHei-25,
                              xMiddleEnd,yMiddleEnd+endNode.getHeight()/2+14);
     gpLine.append(line,true); 
     g2.draw(gpLine);
  }
  

}
