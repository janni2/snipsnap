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
package org.snipsnap.graph.renderer;

import java.util.*;

import org.snipsnap.graph.calculation.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.dimensions.pic.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.drawing.line.*;
import org.snipsnap.graph.drawing.node.*;
import org.snipsnap.graph.graph.*;


public class DirectedAcyclicGraphRenderer extends ImageGraphRenderer{ //implements Renderer

    private int oldRow;
    private Node lastNode;
    private ArrayList<Node> lineList=new ArrayList<>();
    private HashMap<String, String> nodeList = new HashMap<>();
    private HashMap<Node, String> endNodeList = new HashMap<>();
       
    public void paintLines(Node startNode,Node endNode,int row, GraphRendererContext context){
     
      boolean intersect = checkIntersection(startNode, endNode);
      boolean children =false;
      for(int i = 0;i<((GraphNode)endNode).getParentList().size();i++){
        Node nd = (Node)(((GraphNode)endNode).getParentList().get(i));
        if(nd.getChildrenList().size()>1&&!(nd.equals(startNode))) children = true;
      }
            
   /*  HorizontalSLine line = new HorizontalSLine();      
      int dY=7; 
        if(startNode.getChildrenList().size()>=1 && ((GraphNode)endNode).getParentList().size()>1 && intersect == false){
         if(startNode.getY()>endNode.getY()){
           line.setDYEnd(line.getDYEnd()+dY);//
           line.setDYStart(line.getDYStart()-dY);
         }
         if(startNode.getY()<endNode.getY()){
          //line.setDYStart(line.getDYEnd()+dY);//
          line.setDYEnd(line.getDYEnd()-dY);
         }
       }
       line.drawLines(startNode,endNode,context);*/
           
      HorizontalSLine line = new HorizontalSLine();      
      int dY=7;  
      if(endNodeList.get(endNode)=="true" 
        && nodeList.get(startNode.getName()+endNode.getName())!="true"){
        if(startNode.getChildrenList().size()>1||children==true){
          if(intersect == false){
           line.setDYEnd(line.getDYEnd()+dY);
           
          }
          line.setDYStart(line.getDYStart()-dY);
          line.drawLines(startNode,endNode,context);
        }
        if(startNode.getChildrenList().size()==1){
          line.drawLines(startNode,endNode,context);
        }
        
      }
      else{
        if(nodeList.get(startNode.getName()+endNode.getName())!="true")
         line.drawLines(startNode,endNode,context);
      }
      endNodeList.put(endNode,"true");
      nodeList.put(startNode.getName()+endNode.getName(),"true");   
    }


    private boolean checkIntersection(Node startNode, Node endNode) {
      boolean intersect = false;    
      for(int i = 0; i<((GraphNode)endNode).getParentList().size();i++){
        Node nd = (Node)((GraphNode)endNode).getParentList().get(i);
        if(!(nd.equals(startNode))){
           for(int j = 0;j<nd.getChildrenList().size();j++){
             Node knot = nd.getChildrenList().get(j);
             if(!(knot.equals(endNode))){
               if(startNode.getChildrenList().contains(knot)){
                 intersect = true;
               }
             }
           }
        }
      }
      return intersect;
    }

 
    public void calulatePositionOfNodes(Graph graph,RendererContext context){
      Calculate calculate = new CalculateDirectedAcyclicGraph(context,(DirectedGraph)graph);
      calculate.calculateGraph();  
    }
  
    public Dim calculatePicDimensions(Graph graph,RendererContext context){ 
       PicDim picCalc = new PicDimDirectedAcyclicGraph( (DirectedGraph)graph, ((PicInfo)context.getPicInfo()));
       int picWidth = picCalc.getWidth() + 10;
       int picHeight = picCalc.getHeight() + 10;
       Dim picDim = new Dim(picWidth, picHeight);
       return picDim;
     }
     
   public int getMaxRecWid(Graph graph, PicInfo picInfo,int row){
     int maxPicWid = picInfo.getMaxPicWid()-10;//picDim.getWidth()-10; 
     int maxRecWid = maxPicWid;
     int numberOfRows = graph.getDepth()-1;
     int dx = picInfo.getDBetweenRows();
     maxRecWid = maxPicWid /numberOfRows - dx;
     return maxRecWid;
    }
    
  public void calculateRecDim(RendererContext context,Graph graph,Renderer renderer){
     RecDimCalculationDirectedAcyclicGraph dimRecCalc = new RecDimCalculationDirectedAcyclicGraph(context, (DirectedGraph)graph, renderer);
     boolean fontDecrease = false;
     dimRecCalc.calculateRecDims(fontDecrease);
    
   }
    
  
  public void paintGraph(Graph graph, GraphRendererContext context){ 
    iterateForPaintGraph(((DirectedGraph)graph).getRoot(),0,context); 
    paintMilestones(((DirectedGraph)graph),context);   
  }
  
  private void paintMilestones(DirectedGraph graph,GraphRendererContext imageContext){
    ArrayList<Milestone> milestoneList = graph.getMilestoneList();
    for(int i=0;i<milestoneList.size();i++){
      DrawMilestone drawMilestone = new DrawMilestone(imageContext);
      drawMilestone.drawMilestone(milestoneList.get(i));
    }
  }
  
  public void iterateForPaintGraph(Node node, int row,GraphRendererContext context){
    if(row>=1){
      paintNode(node, row,context);
      for(int i=0;i<node.getChildrenList().size();i++){
        this.paintLines((GraphNode)node,(GraphNode)node.getChildrenList().get(i),row,context);
      }
    }
    lastNode = node;
    oldRow = row;
    ArrayList<Node> nodelist = node.getChildrenList();
    Iterator<Node> iterator = nodelist.iterator();
    while (iterator.hasNext()) {
      node = (GraphNode) iterator.next();
      iterateForPaintGraph(node, row + 1, context);
    }
 }

  public void harmonize(RendererContext context,Graph graph,Renderer renderer){
   HarmonyDirectedAcyclicGraph harmony = new HarmonyDirectedAcyclicGraph(context, (DirectedGraph)graph, renderer);
   harmony.iterateForHarmony();
  }
   
}
