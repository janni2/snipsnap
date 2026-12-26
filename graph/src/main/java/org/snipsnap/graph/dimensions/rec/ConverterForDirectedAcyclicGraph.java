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
package org.snipsnap.graph.dimensions.rec;

import java.util.*;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.graph.*;

public class ConverterForDirectedAcyclicGraph implements Converter{
  private Dim[] recDim;
  private DirectedGraph directedGraph;
  
  public ConverterForDirectedAcyclicGraph(DirectedGraph directedGraph){
    this.directedGraph=directedGraph;
  }
  
  public Dim[] convertNodeDimToRecDim(Node node, int row){
    recDim=new Dim[directedGraph.getDepth()];
    for(int i = 0; i<directedGraph.getDepth();i++){
       recDim[i]= new Dim();
    }
    setRecDim((GraphNode)node,row);
    return recDim;
  }
  
  public void convertRecDimToNodeDim(Dim[] recDim){
     setNodeDim((GraphNode)directedGraph.getRoot(),0,recDim);   
   }
  
  private void setNodeDim(GraphNode node, int row,Dim[] recDim){
   node.setWidth(recDim[node.getLevel()].getWidth());
   ArrayList<Node> nodelist = node.getChildrenList();
   Iterator<Node> it = nodelist.iterator();
   while (it.hasNext()) {
     node = (GraphNode) it.next();
     setNodeDim(node,row+1,recDim);
   }
  }
  
  private void setRecDim(GraphNode node,int row){
   int level =  node.getLevel();
   recDim[level].setWidth(node.getWidth());
   if(recDim[level].getHeight()<node.getHeight()){
    recDim[level].setHeight(node.getHeight());
   }
   ArrayList<Node> nodelist = node.getChildrenList();
   Iterator<Node> iterator = nodelist.iterator();
   while(iterator.hasNext()){
     node =(GraphNode)iterator.next();
     setRecDim(node,row+1);
   }  
 }  

}
