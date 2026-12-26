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
package org.snipsnap.graph.dimensions.pic;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/*Calculates the size of the UML-Graph image. */

public class PicDimUML implements PicDim{
  
    private UMLGraph umlGraph;
    private RendererContext context;
  
    public PicDimUML(UMLGraph umlGraph,RendererContext context){
      this.umlGraph = umlGraph;    
      this.context = context;   
    }
  
/* Determines the width of the image. The width of the widest node plus the distance between two
 * nodes in the x-direction is multiplied by the number of nodes in a row (three if 
 * the number of all nodes is bigger than four, else two).*/
    public int getWidth(){  
      int factor = 3;
      if(umlGraph.getNodeList().size()<=4) factor = 2;
      int width = (getMaxWid()+((PicInfoUML)context.getPicInfo()).getDx())*factor;
      return width+40;
    }
 
/*Gets the width of the widest node of all nodes of the UML-Graph.*/   
    private int getMaxWid(){
      int maxWid=0;
      LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
      Collection<UMLNode> nodeList = nodeMap.values();
      Iterator<UMLNode> iterator =  nodeList.iterator();   
      while(iterator.hasNext()){
        UMLNode umlNode = iterator.next();
        if(maxWid<umlNode.getWidth())maxWid = umlNode.getWidth();
      }
      return maxWid;
    }

/* Determines the height of the image. The height of the heighest node plus the distance 
 * between two nodes in the y-direction ist multiplied by the number of nodes in a column 
 * (one, two or three depending on the number of nodes of the UML graph).*/
    public int getHeight(){
      int factor = 1;
      int numberOfNodes =umlGraph.getNodeList().size();
      if(numberOfNodes>=3) factor = 2;
      if(numberOfNodes>=7) factor = 3;
      int height = (getMaxHei()+((PicInfoUML)context.getPicInfo()).getDy())*factor;
      return height+40;
    }
 
 /*Gets the height of the heighest node of all nodes of the UML-Graph.*/      
    private int getMaxHei(){
       int maxHei=0;
       LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
       Collection<UMLNode> nodeList = nodeMap.values();
       Iterator<UMLNode> iterator =  nodeList.iterator();   
       while(iterator.hasNext()){
         UMLNode umlNode = iterator.next();
         if(maxHei<umlNode.getHeight())maxHei = umlNode.getHeight();
       }
       return maxHei;
    }
}
