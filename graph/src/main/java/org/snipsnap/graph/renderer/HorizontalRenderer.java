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

import org.snipsnap.graph.calculation.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.pic.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.drawing.line.*;

public class HorizontalRenderer extends ImageTreeRenderer{

	public void paintLines(Node startNode, Node endNode,int row, GraphRendererContext context){
     Line line = new HorizontalSLine();
	   line.drawLines(startNode,endNode,context);
	}

  public void calulatePositionOfNodes(Graph graph,RendererContext context){
	  Calculate calculate = new CalculateHorizontal(context,(Tree)graph);
	  calculate.calculateGraph();	
  }
  
  public Dim calculatePicDimensions(Graph graph,RendererContext context){	
		 PicDim picCalc = new PicDimHorizontal( (Tree)graph, ((PicInfo)context.getPicInfo()));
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
 		maxRecWid = maxPicWid / s - dx;
		return maxRecWid;
   }
}
