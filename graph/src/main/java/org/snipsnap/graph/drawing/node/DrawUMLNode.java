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

package org.snipsnap.graph.drawing.node;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/* Implements the method draw. Draws the individual components
 * of the node - rectangle, classes, attributes, methods*/
public class DrawUMLNode implements DrawNode {
  
  private UMLNode node;
  protected RendererContext context;
  
  public DrawUMLNode(UMLNode node, UMLRendererContext context) {
    this.node = node;
    this.context = context;
  }

/*Draws the node.*/
  public void draw(Graphics2D g2) {
     int x = node.getX();
     int y = node.getY();
     int width = node.getWidth();
     int height = node.getHeight();
     Rectangle2D rect = new Rectangle2D.Double(x,y,width,height);
     g2.setColor(Color.white);
     g2.fill(rect);
     g2.setColor(Color.black);
     g2.draw(rect);
     drawClass(g2,x,y);
     drawAttributes(g2,x,y);
     drawMethods(g2, x, y);
  }
 
/* Draws the class name including the words <<interface>> or {abstract} .*/ 
  private void drawClass(Graphics2D g2,int x, int y){
    Font font = ((FontInfo)context.getFontInfo()).getFont();
    FontMetrics fm = g2.getFontMetrics(font);       
    String nodeName = node.getName();  
    int stringLen = fm.stringWidth(nodeName);
    int dx = (node.getWidth() - stringLen) / 2;
    int dy = fm.getHeight(); 
    if(node.isInterface()==true){
      drawInterface(g2, x, y);
      dy = dy + fm.getAscent();
    }
    if(node.getMethods().size()==0&&node.getAttributeList().size()==0){
      dy = node.getHeight()/2+fm.getAscent()/2;
    }
    g2.setFont(font); 
    g2.drawString(nodeName, x + dx, y + dy);
    if(node.isAbstract()){
	   drawAbstract(g2,x,y+dy);    	
    }
  }
  
/*Will draw the word abstract, if the class is an abstract class.*/ 
  private void drawAbstract(Graphics g2,int x,int y){
    Font font = ((FontInfo)context.getFontInfo()).getAttributesFont();
    FontMetrics fm = g2.getFontMetrics(font); 
    int stringLen = fm.stringWidth("{abstract}");   
    int dx = (node.getWidth() - stringLen) / 2;
    int dy = fm.getHeight(); 
    g2.setFont(font); 
    g2.drawString("{abstract}", x + dx, y + dy);
  }
  
/*Will draw the word interface, if the class is an interface.*/   
  private void drawInterface(Graphics g2,int x,int y){
    Font font = ((FontInfo)context.getFontInfo()).getAttributesFont();
    FontMetrics fm = g2.getFontMetrics(font);   
    String s="<<interface>>";
    int stringLen = fm.stringWidth(s);   
    int dx = (node.getWidth() - stringLen) / 2;
    int dy = fm.getHeight()+fm.getDescent(); 
    g2.setFont(font); 
    g2.drawString(s, x + dx, y + dy);
  }
  
/* Draws the attribute names below the class name seperated by a line. */     
  private void drawAttributes(Graphics2D g2,int x, int y){
    Font font = ((FontInfo)context.getFontInfo()).getAttributesFont();
    FontMetrics fm = g2.getFontMetrics(font);   
    int dy=fm.getHeight()+10; 
    if(node.isAbstract()||node.isInterface()) dy = dy + fm.getHeight();
    Line2D line = new Line2D.Double(x,y+dy,x+node.getWidth(),y+dy);
    ArrayList<String> attributeList=node.getAttributeList();
    ArrayList<String> methodList=node.getMethods();
    if(!(attributeList.size()==0&&methodList.size()==0)){
       g2.draw(line);
    }
    for(int i = 0;i<attributeList.size();i++){
      String attrName = (attributeList.get(i));   
      int stringLen = fm.stringWidth(attrName);
      int dx = (node.getWidth() - stringLen) / 2;
      dy = dy+fm.getHeight();
      g2.setFont(font);
      g2.drawString(attrName, x + dx, y + dy);
    }
  }
  
/* Draws the method names below the attribute names seperated by a line. */     
  private void drawMethods(Graphics2D g2, int x, int y) {
    Font font = ((FontInfo)context.getFontInfo()).getAttributesFont();
    FontMetrics fm = g2.getFontMetrics(font);   
    int dy=fm.getHeight()+10; 
    if(node.isAbstract()||node.isInterface()) dy = dy + fm.getHeight();
    dy = dy+node.getAttributeList().size()*fm.getHeight()+10;
    ArrayList<String> methodList=node.getMethods();
    Line2D line1 = new Line2D.Double(x,y+dy,x+node.getWidth(),y+dy);
    if(methodList.size()>0){
      g2.draw(line1);
    }
    for(int i = 0;i<methodList.size();i++){
      String attrName = (methodList.get(i));   
      int stringLen = fm.stringWidth(attrName);
      int dx = (node.getWidth() - stringLen) / 2;
      dy = dy+fm.getHeight();
      g2.setFont(font);
      g2.drawString(attrName, x + dx, y + dy);
    }
  }      
}
