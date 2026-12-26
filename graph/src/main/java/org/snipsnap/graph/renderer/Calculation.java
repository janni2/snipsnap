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

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;

/**
 * Calculates the dimensions of a tree with a renderer
 *
 * @author Elka Ehret
 * @version $id$
 *
 */
public class Calculation {


  public Dim calculate(Graph graph, ImageGraphRenderer renderer, RendererContext context) {
    
    PicInfo picInfo = (PicInfo) context.getPicInfo();
    FontInfo fontInfo =((FontInfo)context.getFontInfo());  
  
    BufferedImage dummyImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_BGR);
    Graphics2D graphicDummy = dummyImage.createGraphics();
    graphicDummy.setFont(fontInfo.getFont());   
    ((GraphRendererContext)context).setGraphics(graphicDummy);
    renderer.examineVLimit(picInfo, graph);
    renderer.calculateRecDim(context,graph,renderer);
    Dim picDim = renderer.calculatePicDimensions(graph, context);  
    ((GraphRendererContext)context).setPicDim(picDim);
    renderer.harmonize(context,graph,renderer);
	  renderer.calulatePositionOfNodes(graph, context);	     
  	return picDim;
  }

  public void examineVLimit(PicInfo picInfo,Graph graph) {
		int vLimit = picInfo.getVLimit();
		int rowCounter = graph.getDepth();
		if (vLimit <= 1) vLimit = 2;// vLimit must be at least 2, otherwise it makes no sense
		if (rowCounter < vLimit) vLimit = rowCounter;
		picInfo.setVLimit(vLimit);
	}
  

  
}
