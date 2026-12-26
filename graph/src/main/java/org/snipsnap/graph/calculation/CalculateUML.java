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
package org.snipsnap.graph.calculation;

import java.util.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/*Calculates the positions (x,y) of the nodes. */
public class CalculateUML implements Calculate{
  
    private UMLGraph umlGraph;
 
    private UMLNode lastNode = null;
    private PicInfoUML picInfo;
  
    public CalculateUML(RendererContext context, UMLGraph umlGraph){
      this.umlGraph = umlGraph;
      this.picInfo =((PicInfoUML)(context.getPicInfo()));
    }

/* In the while loop the maximum width and maximum height of all nodes are determinded.
 * Then the x and y values are set.  */

    public void calculateGraph(){    

      LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
      Collection<UMLNode> nodeList = nodeMap.values();
      Iterator<UMLNode> iterator =  nodeList.iterator();  
	  int maxWid = 0;
	  int maxHei = 0; 
      while(iterator.hasNext()){
        UMLNode umlNode = iterator.next();
        if(maxWid<umlNode.getWidth())maxWid = umlNode.getWidth();
        if(maxHei<umlNode.getHeight())maxHei = umlNode.getHeight();
      }    
	  setXandY(maxWid, maxHei);
    }
    
/* The nodes are arranged in a raster of 3x3, if there are more than four nodes,
 * else in a raster of 2x2.   
 * In the while loop the x and y value for each node is set.*/    
    private void setXandY(int maxWid, int maxHei) {
      int column = 0;
      int row = 0;
      int numberOfColumns=2;
      int numberOfNodes=umlGraph.getNodeList().size();
      if(numberOfNodes>=5) numberOfColumns=3;
      LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
        Collection<UMLNode> nodeList = nodeMap.values();
        Iterator<UMLNode> iterator =  nodeList.iterator();     
        while(iterator.hasNext()){
          UMLNode umlNode = iterator.next();
          setXValue(umlNode,maxWid,column);
          setYValue(umlNode,maxHei,row); 
          lastNode = umlNode;    
          column++;
          if(column == numberOfColumns){  
            column =0;
            row++;
          }
        }
    }
 
 /*Sets the x values of the current node.*/   
    private void setXValue(UMLNode node,int maxWid, int column){
   // dx is the distance between two nodes in x direction, 
   // if the nodes all would have the maximum width.  
	  int	dx = picInfo.getDx(); 
   // width of a raster square
      int widthOfaSquare = maxWid+dx; 
   // There should be a little margin on the left side.
      int xStart = (int)(0.25*dx);    
   // centre of the raster square
      int xMiddle = xStart+widthOfaSquare/2+widthOfaSquare*column;
   // Upper left point of the current node. 
      int x= xMiddle-node.getWidth()/2;
	  node.setX(x);
    }
    
/*Sets the y values of the current node. For explanation see setXValue.*/   
    private void setYValue(UMLNode node, int maxHei, int row){
	  int dy = picInfo.getDy();
	  int heightOfaSquare = maxHei+dy; 
	  int yStart = (int)(0.25*dy);   
	  int yMiddle = yStart+heightOfaSquare/2+heightOfaSquare*row; 
	  int y= yMiddle-node.getHeight()/2;
	  node.setY(y);
    }
}
