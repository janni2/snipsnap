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
import org.snipsnap.graph.graph.uml.*;
import org.snipsnap.graph.renderer.*;

/*Calculate the size (width and height) of each node.*/
public class RecDimCalculationUML {
  
  private FontInfo fontInfo;
  private UMLGraph umlGraph;
  private Graphics2D g2;
  
  public RecDimCalculationUML(RendererContext context, UMLGraph umlGraph, UMLGraphRenderer renderer) {
    this.fontInfo = (FontInfo) context.getFontInfo();
    this.g2 =  context.getGraphics();
    this.umlGraph = umlGraph;
  }
/*Gets and sets the height and width of each node.*/
  public void calculate(){
    LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
    Collection<UMLNode> nodeList = nodeMap.values();
    Iterator<UMLNode> iterator =  nodeList.iterator();
    while(iterator.hasNext()){
      UMLNode node = iterator.next();
      node.setHeight(getHeight(node));
      node.setWidth(getWidth(node));     
    }
  }
 /*Calculates the height of a node. The height depends on the font and
 * of the number of attributes and methods. */
  private int getHeight(UMLNode node){
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    FontMetrics fmAttr = g2.getFontMetrics(fontInfo.getAttributesFont());
    int height=0;
    height=fmAttr.getHeight()*node.getAttributeList().size();
    height=height+fmAttr.getHeight()*node.getMethods().size();
    height=height+fm.getHeight();
    //need additional place for the seperating lines
    if(node.getMethods().size()>0
      && node.getAttributeList().size()>=0){
        height += 2*fm.getHeight();
      }
    else if(node.getMethods().size()==0
       && node.getAttributeList().size()>0){
         height += fm.getHeight();
    }
    //if the class is abstract or an interface
    if(node.isAbstract()||node.isInterface()){ 
       height = height + fm.getHeight();
    }
	//minimum height
    if(height<40) height = 40;
    return height;
  }
 
/* Calculates the width of a node. The width depends on the font. The width is
 * simply the width of the longest string (attribute name, method name or class 
 * name) in the node.  */ 
  private int getWidth(UMLNode node){
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    FontMetrics fmAttr = g2.getFontMetrics(fontInfo.getAttributesFont());   
    int width=fm.stringWidth(node.getName());
    int w=0;
    if(node.isAbstract())  w=fm.stringWidth("{abstract}");
    if(node.isInterface()) w=fm.stringWidth("<<interface>>");
    if(w>width) width=w;
    ArrayList<String> attributeList=node.getAttributeList();
    for(int i = 0;i<attributeList.size();i++){
      int wA = fmAttr.stringWidth(attributeList.get(i));
      if(wA>width) width = wA;
    }
    ArrayList<String> methodList=node.getMethods();
    for(int i = 0;i<methodList.size();i++){
      int wM = fmAttr.stringWidth((methodList.get(i)));
      if(wM>width) width = wM;
    }
    if(width<70) width =70;
    return width+10;
  }
}
