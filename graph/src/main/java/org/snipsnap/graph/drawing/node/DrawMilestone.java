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

import org.snipsnap.graph.graph.Node;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.graph.GraphNode;
import org.snipsnap.graph.graph.Milestone;

public class DrawMilestone {
  
  private GraphNode lastNode;
  private Graphics2D g2;
  private RendererContext context;
  private Font dateFont = new Font("Helvetica",Font.PLAIN,12);
  
  public DrawMilestone(GraphRendererContext context){
    this.g2 = context.getGraphics();
    this.context = context;
  }
  
  public void drawMilestone(Milestone milestone){   
    ArrayList<Node> dependList=milestone.getDependList();
    lastNode = (GraphNode)dependList.get(0);
    for(int i = 1;i<dependList.size();i++){
      GraphNode node = (GraphNode)dependList.get(i);
      if(node.getLevel()>=lastNode.getLevel()){
        lastNode = node;
      }
    }
    int x = lastNode.getX()+lastNode.getWidth()+7;
    int y = 30;
    int length =((GraphRendererContext)context).getPicDim().getHeight()+5-y;
    int thickness = 2;
    //drawLine(x,y-2,thickness,length);
    g2.setColor(Color.blue);
    drawTriangle(x,y);
    drawDate(x,y-15,milestone.getDate()); 
    g2.setColor(Color.black);  
  }
  
  public void drawLine(int x, int y,int thickness ,int length){
    
    Rectangle2D line = new Rectangle2D.Double(x, y, thickness, length);
    g2.setColor(Color.blue);
    g2.draw(line);
  }
  
  public void drawTriangle(int x, int y){
    GeneralPath gp = new GeneralPath();
    gp.moveTo(x, y);
    gp.lineTo(x - 10, y - 12);
    gp.lineTo(x + 10, y - 12);
    gp.lineTo(x , y);
    g2.fill(gp);
  }
  
  public void drawDate(int x, int y, String date){
    g2.setFont(dateFont);
    FontMetrics fm = g2.getFontMetrics(dateFont);
    int strLen = fm.stringWidth(date);
    g2.drawString(date,x-strLen/2,y);
  }
  
}
