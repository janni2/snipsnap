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
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.drawing.line.*;

public class ExplorerRenderer extends ImageTreeRenderer {
    
	public void paintLines(Node startNode, Node endNode,int row,GraphRendererContext context){
	   Line line = new LLine();
	   line.drawLines(startNode,endNode,context);
	}
  
  public void calulatePositionOfNodes(Graph graph,RendererContext context){
	  Calculate calculate = new CalculateExplorer(context,(Tree)graph);
	  calculate.calculateGraph();	
  }
  
  public Dim calculatePicDimensions(Graph graph,RendererContext context){	
	  PicDim picCalc = new PicDimExplorer((Tree) graph, ((PicInfo)context.getPicInfo()));
	  int picWidth = picCalc.getWidth() + 10;
	  int picHeight = picCalc.getHeight() + 10;
	  Dim picDim = new Dim(picWidth, picHeight);
	  return picDim;
  }
  
  public int getMaxRecWid(Graph graph, PicInfo picInfo,int row){
		 int maxPicWid = picInfo.getMaxPicWid() - 10;
	   int maxRecWid = maxPicWid;
	 	 int s = graph.getDepth();
		 int dx = picInfo.getDBetweenRows();
		 maxRecWid = (int) (1.25 * maxPicWid / s);
	   return maxRecWid;
  }
  
  public void calculateRecDim(RendererContext context,Graph graph,Renderer renderer){
    RecDimCalculation dimRecCalc = new RecDimCalculation(context,(Tree)graph, renderer);
    boolean fontDecrease = false;
    dimRecCalc.calculateRecDims(fontDecrease);
  }
  
  public void paintGraph(Graph graph, GraphRendererContext context){
    iterateForPaintGraph(((Tree)graph).getRoot(),1,context);
  }
  
  public void iterateForPaintGraph(Node node, int row,GraphRendererContext context){
    this.paintNode(node, row,context);
    if(row>1) this.paintLines(((TreeNode)node).getParent(),(TreeNode)node,row,context); 
    ArrayList<Node> nodelist = node.getChildrenList();
    Iterator<Node> iterator = nodelist.iterator();
    while (iterator.hasNext()) {
        node = (TreeNode) iterator.next();
        this.iterateForPaintGraph(node, row + 1, context);
    }
   }
}
