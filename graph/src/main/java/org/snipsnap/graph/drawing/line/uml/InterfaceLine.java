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

package org.snipsnap.graph.drawing.line.uml;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/* Draws the interface symbol (a lollipop). The interfaces are paint
 * at the top edge of the node. The first at the left side of this top 
 * edge and the second one at the right side of this top edge.*/
public class InterfaceLine implements UMLLine {

  public void drawLines(UMLRendererContext umlContext, Connection con, String direction) {
    UMLNode startNode = con.getStartNode();
    Font font = ((FontInfo)umlContext.getFontInfo()).getAttributesFont();
    Graphics2D g2 = umlContext.getGraphics();
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    
    //distance between two nodes
    int dy = ((PicInfoUML)umlContext.getPicInfo()).getDy();
    int height = (int)(0.6*dy); //height of the lollipop circle (upper left corner)
    int diameter = (int)(0.25*dy); //diameter of the lollipop circle
    int startY = startNode.getY();
    int startX = getStartX(con, startNode,diameter);
    
    String interfaceName = con.getEndNode().getName();
    g2.drawString(interfaceName,startX  + diameter / 2 - fm.stringWidth(interfaceName) - 2,
                                 startY - height + diameter + fm.getAscent());
    Ellipse2D ellipse = new Ellipse2D.Double(startX ,startY - height, diameter, diameter);
    g2.draw(ellipse);
    Line2D line = new Line2D.Double( startX  + diameter / 2, startY,
                  startX + diameter / 2,startY - height + diameter);
    g2.draw(line);
  }

 /* If there are two interface, the second one must be on right side of
  * the top edge of the node, else on the left side. */
  private int getStartX(Connection con, UMLNode startNode, int diameter) {
    int countInterfaces = 0;
    int startX = startNode.getX();
    ArrayList<Connection> interfaceList =  startNode.getInterfaceList();
    for (int i = 0; i < interfaceList.size(); i++) {
      countInterfaces++;
      if (countInterfaces == 2 && interfaceList.get(i).equals(con)) {
        startX =  startX+startNode.getWidth()-diameter;
      }
    }
    return startX;
  }

}
