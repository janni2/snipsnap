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

import org.snipsnap.graph.drawing.line.*;
import org.snipsnap.graph.drawing.node.*;
import org.snipsnap.graph.calculation.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.pic.*;
import org.snipsnap.graph.graph.*;

public class MindMapRenderer extends ImageTreeRenderer {

  public void paintNode(Node node, int row, GraphRendererContext context) {
    BaseDrawNode gNode = null;
    if (row == 1) {
      gNode = new BoxNode((TreeNode)node, context);
    } else {
      gNode = new TextAboveLineNode((TreeNode)node, context);
    }
    gNode.draw(context.getGraphics());
  }
  
  public void paintLines(Node startNode, Node endNode,int row, GraphRendererContext context){
    Line line;
    if(row==2){
      line = new ThickCubicLine();
      line.drawLines(startNode,endNode,context);
    }
    if(row>2){
      line = new ThinCubicLine();
      line.drawLines(startNode,endNode,context);
    }
	}
	
	public void calulatePositionOfNodes(Graph graph,RendererContext context){
		Calculate calculate = new CalculateMindMap(context,(Tree)graph);
		calculate.calculateGraph();	
		ContractRecsForMindMap conRecs = new ContractRecsForMindMap((Tree)graph,context);
	  conRecs.contractGraph();
	  ContractMindMapPicture conPic = new ContractMindMapPicture((Tree)graph,context);
	  conPic.cutWhiteArea();
 	}
 	
	public Dim calculatePicDimensions(Graph graph,RendererContext context){	
		 PicDim picCalc = new PicDimMindMap((Tree)graph, ((PicInfo)context.getPicInfo()));
		 int picWidth = picCalc.getWidth() + 10;
		 int picHeight = picCalc.getHeight() + 10;
		 Dim picDim = new Dim(picWidth, picHeight);
		 return picDim;
	 }
	 
	public int getMaxRecWid(Graph graph, PicInfo picInfo,int row){
		 int maxPicWid = (picInfo.getMaxPicWid() - 10)/2;
		 int rowCounter = graph.getDepth();
		 int maxRecWid = maxPicWid;
		 int s = rowCounter;
     int dx = picInfo.getDBetweenRows();
     maxRecWid = maxPicWid / s - dx;
		 return maxRecWid;
	}

}
