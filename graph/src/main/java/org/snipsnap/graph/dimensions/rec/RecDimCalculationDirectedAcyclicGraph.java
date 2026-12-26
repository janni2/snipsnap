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
import java.awt.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.renderer.*;


public class RecDimCalculationDirectedAcyclicGraph extends RecDimCalculation{

  private int oldRow = 1;
  private FontInfo fontInfo;
  private DirectedGraph directedGraph;
  private ImageGraphRenderer renderer;
  private Graphics2D g2;
  private boolean fontDecrease;
  private HashMap<String, Node> nodeMap = new HashMap<>();

  public RecDimCalculationDirectedAcyclicGraph(RendererContext context, DirectedGraph directedGraph, Renderer renderer) {
    super(context,directedGraph,renderer);
    this.fontInfo = (FontInfo) context.getFontInfo();
    this.g2 =  ((GraphRendererContext)context).getGraphics();
    this.directedGraph = directedGraph;
    this.renderer=(ImageGraphRenderer)renderer;
  }
  
  public void calculateRecDims(boolean fontDecrease) {
    setLevel((GraphNode)directedGraph.getRoot(),0);
    Dim[] recDim = calculate(fontDecrease);
    for (int i = 0; i <graph.getDepth(); i++) {
     recDim[i].setWidth(recDim[i].getWidth() + 8);
    }
    ConverterForDirectedAcyclicGraph convert = new ConverterForDirectedAcyclicGraph(directedGraph);
    convert.convertRecDimToNodeDim(recDim);
   
    
  }
  
  private void setLevel(GraphNode node, int row){ 
    if(node.getLevel()<=row){
      node.setLevel(row);
    } 
    ArrayList<Node> nodelist = node.getChildrenList();
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (GraphNode) it.next();
      setLevel(node,row+1);
    }
  }
  
  public Dim[] iterateForRecDim(Node node, int row, Dim[] recDim,boolean fontDecrease){
    iterateForRecWid(node,row,recDim,fontDecrease);
    iterateForRecHei(node,fontDecrease);
    return recDim;
  } 
  
  public void iterateForRecHei(Node node,  boolean fontDecrease) {
    int level = ((GraphNode)node).getLevel();
    ArrayList<Node> nodelist = node.getChildrenList();
    int recHeiRow = this.getRecHeiRow(node,level);
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = it.next();
      iterateForRecHei(node,fontDecrease);
    }
  }
  
  public Dim[] iterateForRecWid(Node node, int row, Dim[] recDim,boolean fontDecrease) {
    int level = ((GraphNode)node).getLevel();
    ArrayList<Node> nodelist = node.getChildrenList();
    int recWidRow = this.getRecWidRow(node, level);
    recDim[((GraphNode)node).getLevel()] = new Dim(recWidRow + 5, 0);
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = it.next();
      iterateForRecWid(node, row + 1, recDim,fontDecrease);
    }
    return recDim;
  }
  
  public int getRecHeiRow(Node node,int row) {
     FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
     int recHei= (int)(fm.getAscent() * (2.5 + node.getNameAttributes().size()));
     int lengthOfNodeName = fm.stringWidth(node.getName()); 
     if (lengthOfNodeName-8 > recWid[((GraphNode)node).getLevel()] && row >= 1){
        recHei = recHei + fm.getAscent();
     }
     node.setHeight(recHei);
     return recHei;
   }
   
  /*public int getRecWidRow(Node node, int row) {
    int level = ((GraphNode)node).getLevel();
     FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
     FontMetrics fmAttr = g2.getFontMetrics(fontInfo.getAttributesFont());
     String nodeName = node.getName();
     int lengthOfNodeName = fm.stringWidth(nodeName); //length of the nodeName
     int maxLength = nodeNameCompareAttrNames(node, level, fmAttr, lengthOfNodeName);
     boolean nodeAlreadyExamine = false;
     if(!(nodeMap.get(node.getName())==null)){
       nodeAlreadyExamine =true;
     }
     if ((maxLength == lengthOfNodeName) 
          && (lengthOfNodeName >= recWid[level])
          && nodeAlreadyExamine==false) {
       if (lengthOfNodeName <= renderer.getMaxRecWid(graph,picInfo, level)) {
         recWid[level] = lengthOfNodeName;
       }
     }
     nodeMap.put(node.getName(),node);
     while (lengthOfNodeName / 2 > recWid[level] && nodeAlreadyExamine==false){
        recWid[level] += 5;
     }   
     return recWid[level];
   }*/

}
