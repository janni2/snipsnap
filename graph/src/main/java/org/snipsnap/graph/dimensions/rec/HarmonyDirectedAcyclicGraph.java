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

import java.awt.*;
import java.util.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.renderer.*;

public class HarmonyDirectedAcyclicGraph{
  
  private DirectedGraph directedGraph;
  private Dim recDim[];
  private Dim picDim;
  private PicInfo picInfo;
  private FontInfo fontInfo;
  private DirectedAcyclicGraphRenderer renderer;
  private HashMap<String, Node> nodeMap = new HashMap<>();
  private Graphics2D g2;

  public HarmonyDirectedAcyclicGraph(RendererContext context, DirectedGraph directedGraph, Renderer renderer) {  
   this.picDim = ((GraphRendererContext)context).getPicDim(); 
   this.picInfo = (PicInfo) context.getPicInfo(); 
   this.fontInfo = (FontInfo) context.getFontInfo();
   this.g2 = ((GraphRendererContext)context).getGraphics();
   this.directedGraph = directedGraph;
   this.renderer=(DirectedAcyclicGraphRenderer)renderer;
  }

  public void iterateForHarmony() {
   
    int maxPicWid = picInfo.getMaxPicWid();
    int picWid = picDim.getWidth();  
    if (maxPicWid > picWid){
      picDim.setWidth(maxPicWid);
    }
    else{
      picInfo.setMaxPicWid(picWid);
    }
    ConverterForDirectedAcyclicGraph convert = new ConverterForDirectedAcyclicGraph(directedGraph);
    recDim = convert.convertNodeDimToRecDim((GraphNode)directedGraph.getRoot(),0);
  // test((GraphNode)directedGraph.getRoot(),1);
    iterate((GraphNode)directedGraph.getRoot(),0,recDim);
  // test((GraphNode)directedGraph.getRoot(),1);
  }
  
  private void test(GraphNode node,int row){  
     ArrayList<Node> nodelist = node.getChildrenList();
     Iterator<Node> iterator = nodelist.iterator();
     while(iterator.hasNext()){
       node =(GraphNode)iterator.next();
       test(node,row+1);
     }  
   } 
  
  private void iterate(GraphNode node, int row, Dim[] recDim) {
    ArrayList<Node> nodelist = node.getChildrenList();
    Iterator<Node> it = nodelist.iterator();
    if(nodeMap.get(node.getName())==null){
      makeWider(row,node); 
    }
    nodeMap.put(node.getName(),node);
    while (it.hasNext()) {
      node = (GraphNode) it.next();
      iterate(node, row + 1, recDim);
    }
  }

  private void makeWider(int row, GraphNode node) {
    int recWid = recDim[node.getLevel()].getWidth();
    int recHei = recDim[node.getLevel()].getHeight();
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    int maxPlace = getMaxRecWid(directedGraph,picInfo);
    int nodeStringLength = fm.stringWidth(node.getName());
    boolean halved=false;  
    if(nodeStringLength>node.getWidth()-8){
       halved=true;
    }
    
    if (maxPlace >= recWid && recWid < recHei *1.7) {
      recWid = (int) (recHei * 1.7);
      while (maxPlace < recWid) recWid--;
    }
    node.setWidth(recWid);   
    if(nodeStringLength<node.getWidth()-8&&halved==true){
        node.setHeight(node.getHeight()-fm.getAscent());
    }  
  }
  
  public int getMaxRecWid(DirectedGraph directedGraph, PicInfo picInfo){
    int maxRecWid=renderer.getMaxRecWid(directedGraph,picInfo,1);
    int hangOver = 0;
    for(int i = 2; i< recDim.length;i++){
      if(recDim[i].getWidth()>maxRecWid){
        hangOver=hangOver+ recDim[i].getWidth()-maxRecWid;
      }
    }
    hangOver = hangOver/(directedGraph.getDepth()-1);
    maxRecWid=maxRecWid-hangOver;  
    return maxRecWid;
   }
}
