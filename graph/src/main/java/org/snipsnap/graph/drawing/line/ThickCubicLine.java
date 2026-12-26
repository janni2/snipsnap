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
 
 
//WARNING : only for TreeNodes
package org.snipsnap.graph.drawing.line;

import java.awt.*;
import java.awt.geom.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.*;

public class ThickCubicLine implements Line{;

  public void drawLines(Node startNode, Node endNode, GraphRendererContext context) {
    
		Graphics2D g2 = context.getGraphics();
		int signed=1;
		TreeNode nd =(TreeNode)endNode;
		while(!(nd.getParent().getParent()==null)){
			nd = nd.getParent();
		}
		if (endNode.getX() < context.getPicDim().getWidth() / 2 
				&& nd.getParent().getChildrenList().size() != 1){
				 signed = -1;
		}
	     	
		int xPrev = startNode.getX();
		int yPrev = startNode.getY();
		int recWid = endNode.getWidth();
		int recHei = endNode.getHeight();
		int recWidPrev=startNode.getWidth();
		int recHeiPrev=startNode.getHeight();
 		int dX = ((PicInfo)context.getPicInfo()).getDBetweenRows();
  	int recHeiHalf = endNode.getHeight() / 2;

  	int xStart, yStart, xEnd, yEnd;
 	 	if(signed==1){
			xStart = xPrev + recWidPrev;    
			xEnd = endNode.getX();	
 		}
  	else{
    	xStart = xPrev;
    	xEnd = endNode.getX() + recWid;
  	}

  	yStart = yPrev + recHeiPrev/ 2;
  	yEnd = endNode.getY() + recHeiHalf;

  	int xCrtl1 = xEnd - signed* dX / 2;
  	int yCrtl1 = yStart;
  	int xCrtl2 = xStart;
  	int yCrtl2 = yEnd;

	
		if(yStart==yEnd){
			GeneralPath boldLine = new GeneralPath();
			boldLine.moveTo(xStart, yStart-recHeiPrev/4);
			boldLine.quadTo(xStart, yCrtl1,xEnd+dX*signed,yEnd);
			boldLine.quadTo(xStart, yCrtl1,xStart, yStart+recHeiPrev/4);     
			boldLine.lineTo(xStart, yStart-recHeiPrev/4);
			g2.fill(boldLine);       			       	
		}
		
		GeneralPath boldBranch = new GeneralPath();
		boldBranch.moveTo(xStart-signed*recWidPrev/2, yStart);
		boldBranch.curveTo(xCrtl1, yCrtl1, xCrtl2, yCrtl2,xEnd, yEnd);
		boldBranch.curveTo(xCrtl2-2*signed, yCrtl2, xCrtl1-(10*signed/2), yCrtl1,xStart-signed*
		(10+recWidPrev/2), yStart);     
		boldBranch.lineTo(xStart-signed*recWidPrev/2, yStart);
  
		GeneralPath normalBranch = new GeneralPath();
		normalBranch.moveTo(xStart-signed*recWidPrev/2, yStart);
		normalBranch.curveTo(xCrtl1, yCrtl1, xCrtl2, yCrtl2,xEnd, yEnd);
		normalBranch.curveTo( xCrtl2, yCrtl2,xCrtl1, yCrtl1,xStart-signed*recWidPrev/2+1, yStart);
		boldBranch.lineTo(xStart-signed*recWidPrev/2, yStart);
		
	
		Rectangle2D rect = new Rectangle2D.Double(xPrev, yPrev, recWidPrev, recHeiPrev);   							
		drawBoldBranches(g2, boldBranch, normalBranch, rect);
		
		Line2D line = new Line2D.Double(xEnd, yEnd, xEnd + signed*recWid, yEnd);
		g2.draw(line);//node-line
	
  }

	private void drawBoldBranches(Graphics2D g2,GeneralPath boldBranch,	GeneralPath normalBranch,	Rectangle2D rect) {
		g2.draw(rect);	
		Area a = new Area(boldBranch);
		Area b = new Area(rect);
		Area c= new Area(normalBranch);
		b.intersect(a);
		a.subtract(b);				
		g2.fill(a);
		Area b1 = new Area(rect);
		b1.intersect(c);
		c.subtract(b1);
		g2.draw(c);
	}
}
