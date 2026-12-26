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

import org.snipsnap.graph.context.FontInfo;
import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.context.PicInfo;
import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.dimensions.rec.HarmonyTree;
import org.snipsnap.graph.dimensions.rec.RecDimCalculation;
import org.snipsnap.graph.graph.Graph;
import org.snipsnap.graph.graph.Node;
import org.snipsnap.graph.graph.Tree;
import org.snipsnap.graph.graph.TreeNode;

public abstract class ImageTreeRenderer extends ImageGraphRenderer{
	
	private int oldRow = 1;
  public abstract void paintLines(Node startNode, Node endNode,int row, GraphRendererContext context);
  public abstract int getMaxRecWid(Graph graph, PicInfo picInfo,int row);
  public abstract Dim calculatePicDimensions(Graph graph,RendererContext context);
  public abstract void calulatePositionOfNodes(Graph graph,RendererContext context); 
 				  
	public void paintGraph(Graph graph, GraphRendererContext context){
		 iterateForPaintGraph(((Tree)graph).getRoot(),1,context);
	}
  
  public void iterateForPaintGraph(Node node, int row,GraphRendererContext context){
     oldRow = row;
     this.paintNode(node,row, context);
     if(row>1) this.paintLines(((TreeNode)node).getParent(),node,row,context);
     FontInfo fontInfo = (FontInfo) context.getFontInfo();
     ArrayList<Node> nodelist = node.getChildrenList();
     Iterator<Node> iterator = nodelist.iterator();
     while (iterator.hasNext()) {
       node = (TreeNode) iterator.next();
       if (oldRow < row + 1) fontInfo.changeFontSize("minus", row + 1, oldRow);
       if (oldRow > row + 1) fontInfo.changeFontSize("plus", row + 1, oldRow);
       iterateForPaintGraph(node, row + 1, context);
     }
  }

  public void calculateRecDim(RendererContext context,Graph graph,Renderer renderer){
     RecDimCalculation dimRecCalc = new RecDimCalculation(context, (Tree)graph, renderer);
     boolean fontDecrease = true;
     dimRecCalc.calculateRecDims(fontDecrease);
   }
  
  public void harmonize(RendererContext context,Graph graph,Renderer renderer){
    HarmonyTree harmony = new HarmonyTree(context, (Tree)graph,(ImageGraphRenderer) renderer);
    harmony.iterateForHarmony();
  }
  
}
