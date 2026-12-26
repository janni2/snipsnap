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
import java.awt.geom.Line2D;
import java.util.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;

public abstract class BaseDrawNode implements DrawNode {
  protected Node node;
  protected RendererContext context;

  public BaseDrawNode(Node node, RendererContext context) {
    this.node = node;
    this.context = context;
  }

  public abstract void draw(Graphics2D g2);
  
  protected void drawText(Graphics2D g2, int x, int y) {
    setColor(g2);   
    drawStrings(g2, x, y);
    drawStatus(g2, x, y);
    g2.setColor(Color.black);
    
  }

  private void drawStrings(Graphics2D g2, int x, int y) {
     int recWid = node.getWidth();
      Font font = ((FontInfo)context.getFontInfo()).getFont();
      FontMetrics fm = g2.getFontMetrics(font);    
      String nodeName = node.getName();   
      int stringLen = fm.stringWidth(nodeName);
      if (recWid - 8 >= stringLen/*&&nodeName.indexOf(32)==-1*/) {
        int dx = (recWid - stringLen) / 2;
        int dy = (2/*+i*/) * (fm.getAscent() - fm.getDescent());
        g2.setFont(font);
        g2.drawString(nodeName, x + dx, y + dy);
        drawAttributes(g2, x, y, 0,false);
      } else {
         int i = 0;     
         int halfStringLength = nodeName.length()/2;
         int marker = 0;
         int diff=100;
         while(/*nodeName.charAt(i)!=32&&*/i<nodeName.length()){
            if(nodeName.charAt(i)==32){  
               if(diff<Math.abs(i-halfStringLength)) break;
               diff=Math.abs(i-halfStringLength);
               marker=i;
            }
           i++;
        }
        String s1 = nodeName.substring(0,marker);
        String s2 = nodeName.substring(marker+1);
        int dy1 = 2 * (fm.getAscent() - fm.getDescent());
        int dy2 = (int)(3.5 * (fm.getAscent() - fm.getDescent()));
        int dx1 = (recWid - fm.stringWidth(s1)) / 2;
        int dx2 = (recWid - fm.stringWidth(s2)) / 2;
        g2.setFont(font);
        g2.drawString(s1, x + dx1, y + dy1);
        g2.drawString(s2, x + dx2, y + dy2);
        drawAttributes(g2, x, y, 1,true);
      }
  }
  
  
 

  private void drawStatus(Graphics2D g2, int x, int y) {
    g2.setColor(Color.red);
    String status = node.getAttribute("status");
    if("done".equals(status)){
      Line2D line = new Line2D.Double(x, y+node.getHeight(), x+node.getWidth(), y);
      g2.draw(line);     
    }
  }

  private void setColor(Graphics2D g2) {
    String colorString = node.getAttribute("color");   
    Color color = getColor(colorString);
    if (color != null) {
      g2.setColor(color);
    } else {
      g2.setColor(Color.black);
    }
  }

  private void drawAttributes(Graphics2D g2, int xvalue, int yvalue, int k,boolean halved) {
    double add = 0.0;
    if(halved==true) add = 0.5; else add = 0.0;
    FontInfo info = (FontInfo) context.getFontInfo();
    Font font = info.getFont();
    Font fontAttr = info.getAttributesFont();

    FontMetrics fm = g2.getFontMetrics(font);
    FontMetrics fmAttr = g2.getFontMetrics(fontAttr);
    String nodeName = node.getName();
    ArrayList<String> attributes = node.getNameAttributes();
    int recWid = node.getWidth();
    int recHei = node.getHeight();

    if (attributes != null) {
      int dx;
      int dy = (int)((2+add + k) * (fm.getAscent() - fm.getDescent()));//
      Iterator<String> iterator = attributes.iterator();
      while (iterator.hasNext()) {
        String nodeAttr = iterator.next();
        int stringLength = fmAttr.stringWidth(nodeAttr);
        dx = (recWid - stringLength) / 2;
        dy = dy + fm.getAscent() + (int) (0.5 * fm.getDescent());
        g2.setFont(fontAttr);
        g2.drawString(nodeAttr, xvalue + dx, yvalue + dy);
      }
    }
  }

  protected Color getColor(String colorString) {
    if (colorString == null) return null;
    Map<String, Color> colors = makeColorMap();
    Color color = null;
    if (colorString.startsWith("#")) {
      try {
        color = Color.decode(colorString);
      } catch (NumberFormatException nfe) {
        color = null;
      }
    } else {
      color = colors.get(colorString);
    }
    return color;
  }

  private Map<String, Color> makeColorMap() {
    Map<String, Color> colors = new HashMap<>();
    colors.put("blue", Color.blue);
    colors.put("black", Color.black);
    colors.put("cyan", Color.cyan);
    colors.put("darkGray", Color.darkGray);
    colors.put("gray", Color.gray);
    colors.put("green", Color.green);
    colors.put("lightGray", Color.lightGray);
    colors.put("magenta", Color.magenta);
    colors.put("orange", Color.orange);
    colors.put("pink", Color.pink);
    colors.put("red", Color.red);
    colors.put("white", Color.white);
    colors.put("yellow", Color.yellow);
    return colors;
  }
}