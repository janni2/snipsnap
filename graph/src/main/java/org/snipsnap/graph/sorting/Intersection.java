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
package org.snipsnap.graph.sorting;

import java.awt.Point;
import java.awt.geom.Line2D;
import java.util.ArrayList;

/*Checks whether two pairwise different lines of a line list cut themselves. */

public class Intersection {
	
	private Point leftTopCorner; //of the UML graph
	private Point rightBottomCorner; //of the UML graph
	private int nodeNumber;
	
	public Intersection(Point rightBottomCorner, Point leftTopCorner,int nodeNumber){
			this.leftTopCorner=leftTopCorner;
			this.rightBottomCorner=rightBottomCorner;
			this.nodeNumber=nodeNumber;
	}
 
 /* Goes throw the line list and checks every possible pair of lines for crossings and 
  * counts the crossings. */ 
	public int checkIntersection(ArrayList<Line2D> lineList) {
		int totalCrossings=0;
		for (int i = 0; i < lineList.size(); i++) {
			Line2D line = lineList.get(i);
			ArrayList<Line2D> restList = new ArrayList<>(lineList);
			for (int j = i; j < restList.size(); j++) {
				Line2D otherLine = restList.get(j);
				if (i != j) {
					int singleCrossings = check(line, otherLine);
					totalCrossings += singleCrossings;
				}
			}
		}
		return totalCrossings;
	}
	
/* Checks, if two lines intersect and count the crossings, whereas 
 * the crossings are weighted*/
	private int check(Line2D line1, Line2D line2) {
		int singleCrossings=0;
		boolean intersect = false;
		if (line1.intersectsLine(line2)) {
			if (commonStartOrEndPoint(line1, line2)) {
				if (lieOnTopOfEachOther(line1, line2)
					&& linesAreOuterLines(line1, line2)==false) {
						intersect = true;
						singleCrossings+=10;					
				}
				if (oneLineIsAcross(line1, line2)) {
					intersect = true;
					singleCrossings+=3;
				}
			} 
			else if (linesAreOrthogonal(line1, line2)
					&& linesAreOuterLines(line1, line2)) {
					intersect = false;
			}
			else{
				intersect = true;
				singleCrossings+=1;
			}			
		}		
		if(OnelineIsAMiddleLine(line1, line2)&&nodeNumber>6) {
			intersect = true;
			singleCrossings += 10;
		}
		return singleCrossings;
	}

/*Checks, if two lines have a common start or end point.*/
	private boolean commonStartOrEndPoint(Line2D line1, Line2D line2) {
		if (line1.getP1().equals(line2.getP1())
			|| line1.getP1().equals(line2.getP2())
			|| line1.getP2().equals(line2.getP1())
			|| line1.getP2().equals(line2.getP2())) {
			return true;
		}
		return false;
	}

/*Checks, if the lines are identically, means, if one line lies on the other one.*/
	private boolean lieOnTopOfEachOther(Line2D line1, Line2D line2) {
		if (line2.ptLineDist(line1.getP1()) == 0
			&& line2.ptLineDist(line1.getP2()) == 0
			&& line2.getP1().distance(line2.getP2())
				!= line1.getP1().distance(line1.getP2())) {
			return true;
		}
		return false;
	}

/*Checks, if one line is between two nodes, which are not direct neighbours.*/
	private boolean oneLineIsAcross(Line2D line1, Line2D line2) {
		if (line1.getP1().distance(line1.getP2()) > 2
			|| line2.getP1().distance(line2.getP2()) > 2) {
			return true;
		}
		return false;
	}

/* Checks, if one line lies on the border of the UML graph. It lies on the border, if
 * the gradient is zero (for horizontal lines) or infinity (for vertical lines) and if 
 * the start or end point is a corner point. */
	private boolean linesAreOuterLines(Line2D line1, Line2D line2) {
		double gradient1 =(line1.getY2() - line1.getY1()) / (line1.getX2() - line1.getX1());
		double gradient2 = (line2.getY2() - line2.getY1()) / (line2.getX2() - line2.getX1());
		if ((gradient1 == 0 || gradient2 == 0
			|| Math.abs(gradient1) == 1.0 / 0.0	|| Math.abs(gradient2)== 1.0 / 0.0)
			&& (line1.getP1().equals(leftTopCorner)
				|| line1.getP2().equals(leftTopCorner)
				|| line2.getP1().equals(leftTopCorner)
				|| line2.getP2().equals(leftTopCorner)
				|| line1.getP1().equals(rightBottomCorner)
				|| line1.getP2().equals(rightBottomCorner)
				|| line2.getP1().equals(rightBottomCorner)
				|| line2.getP2().equals(rightBottomCorner))) {
			return true;
		}
		return false;
	}

/*Checks, if two lines are orthogonal to each other. */
	private boolean linesAreOrthogonal(Line2D line1, Line2D line2) {
		if (line1.ptLineDist(line2.getP1()) == 0
			|| line1.ptLineDist(line2.getP2()) == 0
			|| line2.ptLineDist(line1.getP1()) == 0
			|| line2.ptLineDist(line1.getP2()) == 0) {
			return true;
		}
		return false;
	}

/* Checks, if one line is a diagonal (at UML graphs with more than six nodes).*/
	private boolean OnelineIsAMiddleLine(Line2D line1, Line2D line2) {
		if ((line1.getP1().distance(line1.getP2()) >= 2
			&& line1.ptLineDist(new Point(2, 2)) == 0)
			|| (line2.getP1().distance(line2.getP2()) >= 2
				&& line2.ptLineDist(new Point(2, 2)) == 0)) {
			return true;
		}
		return false;
	}
}
