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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.drawing.node.*;
import org.snipsnap.graph.graph.*;


public abstract class ImageGraphRenderer extends Calculation implements Renderer{
  private static final Logger LOG = LoggerFactory.getLogger(ImageGraphRenderer.class);

	
	private int oldRow = 1;
  public abstract void paintLines(Node startNode, Node endNode,int row, GraphRendererContext context);
  public abstract int getMaxRecWid(Graph graph, PicInfo picInfo,int row);
  public abstract Dim calculatePicDimensions(Graph graph,RendererContext context);
  public abstract void calulatePositionOfNodes(Graph graph,RendererContext context); 
  public abstract void calculateRecDim(RendererContext context,Graph graph,Renderer renderer);
  public abstract void harmonize(RendererContext context,Graph graph,Renderer renderer);
  public abstract void paintGraph(Graph graph, GraphRendererContext context);
 				  
  public void render(Graph graph, OutputStream out, RendererContext context){
    Dim picDim = calculate(graph, this, context); //in Superclass
	 ((GraphRendererContext)context).setPicDim(picDim);
	 
    GraphRendererContext imageContext = (GraphRendererContext) context;
    int picWidth = picDim.getWidth();
    int picHeight =picDim.getHeight() + 10;
    BufferedImage realImage = new BufferedImage(picWidth + 10, picHeight, BufferedImage.TYPE_INT_BGR);
    Graphics2D graphicReal = createGraphics2D(realImage, imageContext);
    graphicReal.setRenderingHint( RenderingHints.KEY_ANTIALIASING,
                                  RenderingHints.VALUE_ANTIALIAS_ON);

    imageContext.setGraphics(graphicReal);
		paintGraph(graph,imageContext);		
    writeFile(out, realImage);
  }
  
  public void paintNode(Node node,int row,GraphRendererContext context) {
     BaseDrawNode gNode = new BoxNode(node, context);
     gNode.draw(context.getGraphics());
   }
  
	

  private Graphics2D createGraphics2D(BufferedImage buffy, GraphRendererContext context) {
      Graphics2D graphicReal = buffy.createGraphics();
      graphicReal.setFont(((FontInfo)context.getFontInfo()).getFont());
      graphicReal.setColor(Color.white);
      int picWid = context.getPicDim().getWidth() + 10;
      int picHei = context.getPicDim().getHeight() + 10;
      graphicReal.fill(new Rectangle2D.Double(0, 0, picWid, picHei));
      graphicReal.setColor(Color.black);
      return graphicReal;
    }

  private void writeFile(OutputStream out, BufferedImage buffy) {
     try {
       ImageIO.write(buffy, "png", out); //write the BufferedImage on a png-file
     } catch (IOException e) {
       LOG.warn("unable to write the diagram", e);
     }
   }
}
