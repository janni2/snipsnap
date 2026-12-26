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
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;

public class CalculateDirectedAcyclicGraph implements Calculate{
    
    private DirectedGraph directedGraph;
    private GraphRendererContext context;
    private int oldRow=1;
    private int oldYValue=10;
    private int oldXValue=10;
    private HashMap<String, Node> nodeList;
    private Dim recDim[];
    private int lastY[];
    
    public CalculateDirectedAcyclicGraph(RendererContext context, DirectedGraph directedGraph){
      this.directedGraph = directedGraph;
      this.context = (GraphRendererContext)context;
    }
    
    public void calculateGraph(){
      nodeList=new HashMap<>();
      lastY=new int[directedGraph.getDepth()+1];    
      recDim = new ConverterForDirectedAcyclicGraph(directedGraph).convertNodeDimToRecDim((GraphNode)directedGraph.getRoot(),0);
      iterateForCalculateGraph((GraphNode)directedGraph.getRoot(),0);
    } 
    
    private void iterateForCalculateGraph(GraphNode node, int row) {
      ArrayList<Node> nodelist = node.getChildrenList();   
     
      if(!node.equals(directedGraph.getRoot())&&!(node.equals(nodeList.get(node.getName())))){
        int yvalue = getYValue(row,node);       
        int xvalue = getXValue(row,node);
        node.setX(xvalue);
        node.setY(yvalue);
        oldRow=row;
        lastY[row]=yvalue+node.getHeight();
      }
      nodeList.put(node.getName(),node);
      Iterator<Node> it = nodelist.iterator();
      while (it.hasNext()) {
        node = (GraphNode) it.next();
       
        iterateForCalculateGraph(node, row + 1);
      }
    }
    
    private int getYValue(int row,GraphNode node){
      if(oldRow>row||(oldRow==row/*&&row!=1*/)){
        int y = getLastY(row)+((PicInfo)context.getPicInfo()).getDSameRow();
        oldYValue=y;
        return  y;
      }      
      return oldYValue;
      
    }
    
    private int getXValue(int row,GraphNode node){
      int level = node.getLevel();
      int x = 10 + (level-1)*((PicInfo)context.getPicInfo()).getDBetweenRows();
      for(int i = 1;i<level;i++){
        x=x+recDim[i].getWidth();
      }
      return x;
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
