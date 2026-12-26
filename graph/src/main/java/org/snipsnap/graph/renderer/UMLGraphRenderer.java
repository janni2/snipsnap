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
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import javax.imageio.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.dimensions.pic.*;
import org.snipsnap.graph.drawing.node.*;
import org.snipsnap.graph.graph.uml.*;
import org.snipsnap.graph.sorting.*;
import org.snipsnap.graph.calculation.*;


/* Creates the graph as a image, that means it calculate the size of the image, the
 * size and position of the nodes and write the imaga on a file. 
 * */
public class UMLGraphRenderer extends Calculation{
  private static final Logger LOG = LoggerFactory.getLogger(UMLGraphRenderer.class);
// implements Renderer{
  
/* The order of the nodes is determined by a sorting algorithm such, that there are as few
 * as possible crossings of the lines connecting the nodes.  Then the size of the image and 
 * of the nodes are calculated. Then the positions (x and y values) of the indiviudal nodes
 * are calculated. A BufferedImage ist created and the UML-graph is painted on it and at least
 * written on a png-file.*/
  public void render(UMLGraph umlGraph, OutputStream out, RendererContext context) throws IOException{
  	SortingAlgorithm sortAlg = new TryAllOrders(umlGraph);
	  sortAlg.sortNodes();  
	  Dim picDim = calculateDim(umlGraph, this,context);	
    Calculate cal = new CalculateUML(context, umlGraph);
	  cal.calculateGraph();
    UMLRendererContext umlContext = (UMLRendererContext) context;
    BufferedImage realImage = new BufferedImage(picDim.getWidth(),picDim.getHeight(),
    													 BufferedImage.TYPE_INT_BGR);
    Graphics2D graphicReal = createGraphics2D(realImage, umlContext);
    graphicReal.setRenderingHint( RenderingHints.KEY_ANTIALIASING,
                                  RenderingHints.VALUE_ANTIALIAS_ON);

    umlContext.setGraphics(graphicReal);
    paintGraph(umlGraph,umlContext);   
    writeFile(out, realImage);
  }
 
/* Creates an image. 
 * Calculates the size of the individual rectangles and determines then the size of the whole
 * image.*/  
  public Dim calculateDim(UMLGraph umlGraph, UMLGraphRenderer renderer, RendererContext context) {
	  BufferedImage dummyImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_BGR);
	  Graphics2D graphicDummy = dummyImage.createGraphics();
	  graphicDummy.setFont(((FontInfo)context.getFontInfo()).getFont());  
	  context.setGraphics(graphicDummy);  
	  RecDimCalculationUML recDim = new RecDimCalculationUML(context, umlGraph,renderer);
	  recDim.calculate();
	  PicDim picDimUml = new PicDimUML(umlGraph,context);
	  Dim picDim = new Dim(picDimUml.getWidth(),picDimUml.getHeight());
	  ((UMLRendererContext)context).setPicDim(picDim);
	  return picDim;
  }  
  
/*Paint the lines and nodes of the graph*/
  private void paintGraph(UMLGraph umlGraph, UMLRendererContext umlContext){
    paintLines(umlGraph, umlContext);   
    paintNodes(umlGraph, umlContext);
  }
  
/* First the direction of the line is determined (to the right, left, top or bottom), then
 * the line is drawed.*/
  private void paintLines(UMLGraph umlGraph, UMLRendererContext umlContext) {
    LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
    Collection<UMLNode> nodeList = nodeMap.values();  
    Iterator<UMLNode> iterator =  nodeList.iterator();
    while(iterator.hasNext()){
      UMLNode startNode = iterator.next();     
      ArrayList<Connection> assoList = startNode.getAssociationList();
      for (int i = 0; i< assoList.size();i++){
        Connection conn = assoList.get(i);
        UMLNode endNode = conn.getEndNode();
        String direction = getLineDirection(startNode, endNode);
        conn.draw(umlContext,direction);      
      }
	  	ArrayList<Connection> interfaceList = startNode.getInterfaceList();
			for (int i = 0; i< interfaceList.size();i++){
			  Connection conn = interfaceList.get(i);
			  UMLNode endNode = conn.getEndNode();
			  String direction = getLineDirection(startNode, endNode);
			  conn.draw(umlContext,direction);      
			}
		  ArrayList<Connection> extendsList = startNode.getExtendsList();
			for (int i = 0; i< extendsList.size();i++){
			  Connection conn = extendsList.get(i);
			  UMLNode endNode = conn.getEndNode();
			  String direction = getLineDirection(startNode, endNode);
			  conn.draw(umlContext,direction);      
			}
    } 
  }
  
/* Determines the line direction. There are four directions - left, right, top and bottom. */
  private String getLineDirection(UMLNode startNode, UMLNode endNode) {
    int xMiddleStart = startNode.getX()+ startNode.getWidth()/2;
    int yMiddleStart = startNode.getY()+startNode.getHeight()/2;
    int xMiddleEnd = endNode.getX()+ endNode.getWidth()/2;
    int yMiddleEnd = endNode.getY()+ endNode.getHeight()/2;
    String direction="l";
    if(xMiddleStart<xMiddleEnd)direction = "r";
    else if(xMiddleStart>xMiddleEnd)direction = "l";
    else if(yMiddleStart<yMiddleEnd)direction = "b";
    else if(yMiddleStart>yMiddleEnd)direction = "t";
    return direction;
  }
 
/*Paints the nodes of the graph.*/ 
  private void paintNodes(UMLGraph umlGraph, UMLRendererContext umlContext) {
    LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
    Collection<UMLNode> nodeList = nodeMap.values();    
    Iterator<UMLNode> iterator =  nodeList.iterator();
    while(iterator.hasNext()){
      UMLNode umlNode = iterator.next();     
      DrawNode gNode = new DrawUMLNode(umlNode, umlContext);
      gNode.draw(umlContext.getGraphics());  
    } 
  }
   
/* Creates the real BufferdImage with the real size of the UML-graph. */  
  private Graphics2D createGraphics2D(BufferedImage buffy, UMLRendererContext context) {
    Graphics2D graphicReal = buffy.createGraphics();
    graphicReal.setFont(((FontInfo)context.getFontInfo()).getFont());
    graphicReal.setColor(Color.white);
    int picWid = context.getPicDim().getWidth() + 10;
    int picHei = context.getPicDim().getHeight() + 10;
    graphicReal.fill(new Rectangle2D.Double(0, 0, picWid, picHei));
    graphicReal.setColor(Color.black);
    return graphicReal;
  }
  
/* Writes the BufferedImage on a png-file. */
   private void writeFile(OutputStream out, BufferedImage buffy) {
     try {
       ImageIO.write(buffy, "png", out); 
     } catch (IOException e) {
       LOG.warn("unable to write the diagram", e);
     }
   }
  
  
}