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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

import org.snipsnap.graph.context.PicInfo;
import org.snipsnap.graph.graph.*;

public class PicDimDirectedAcyclicGraph implements PicDim{
  
  private DirectedGraph directedGraph;
  private boolean rowsReady[];
  private PicInfo picInfo ;
  private int width=0;
  private int oldRow=1;
  private HashMap<String, Node> nodeList = new HashMap<>();
  private int oldYValue;
  private int height=0;
  private int lastY[];
  
  public PicDimDirectedAcyclicGraph(DirectedGraph directedGraph, PicInfo picInfo){
    this.directedGraph= directedGraph;
    this.picInfo = picInfo;
  }
  
  public int getHeight(){
    lastY=new int[directedGraph.getDepth()];
    iterateForHeight((GraphNode)directedGraph.getRoot(),0);
    int maxY = 0;
    for(int i = 0;i<lastY.length;i++){
      if(maxY<lastY[i]) maxY=lastY[i];
    }
    return maxY;
  }
  
  public int getWidth(){
    rowsReady=new boolean[directedGraph.getDepth()];
    iterateForWidth((GraphNode)directedGraph.getRoot(),0);
    return width-directedGraph.getRoot().getWidth()-picInfo.getDBetweenRows()+20;
  }
  
  private void iterateForWidth(GraphNode node,int row){ 
    ArrayList<Node> nodeList=node.getChildrenList();
    Iterator<Node> iterator = nodeList.iterator();
    if(rowsReady[row]==false){
      width = width+node.getWidth()+picInfo.getDBetweenRows();
    }
    rowsReady[row]=true;
    while(iterator.hasNext()){
      node = (GraphNode)iterator.next();
      iterateForWidth(node,row+1);
    }  
  }
 
  
  private void iterateForHeight(GraphNode node, int row) {
   ArrayList<Node> nodelist = node.getChildrenList();       
   if(!node.equals(directedGraph.getRoot())&&!(node.equals(nodeList.get(node.getName())))){
     int yvalue = getYValue(row,node);              
     oldRow=row;
     lastY[row]=yvalue+node.getHeight();
   }
   nodeList.put(node.getName(),node);
   Iterator<Node> it = nodelist.iterator();
   while (it.hasNext()) {
     node = (GraphNode) it.next();       
     iterateForHeight(node, row + 1);
   }
 }
  
  private int getYValue(int row,GraphNode node){
    if(oldRow>row||(oldRow==row/*&&row!=0*/)){
      int y = getLastY(row)+picInfo.getDSameRow();
      oldYValue=y;
      return  y;
    }      
    return oldYValue;
  }
  
  
  private int getLastY(int row){
    int maxY=10;
    for(int i = row; i<=oldRow;i++){
      if(maxY<lastY[i]){
        maxY=lastY[i];
      }
    }
    return maxY;
  }
  

}
