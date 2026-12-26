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
package org.snipsnap.graph.calculation;

import org.snipsnap.graph.graph.Node;
import java.util.*;

import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.context.PicInfo;
import org.snipsnap.graph.context.RendererContext;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.dimensions.rec.ConverterForTree;
import org.snipsnap.graph.graph.Tree;
import org.snipsnap.graph.graph.TreeNode;

public class CalculateVertical implements Calculate {
  private PicInfo picInfo;
  private Tree tree;
  private int vLimit;
  private Dim picDim;
  private Dim[] recDim;

  private int oldXvalue = 0;
  private int k = 0;
  private int childrenNumber[];
  private int[] recPerPartFrame; //number of rectangles per row per partFrame
  private int oldRow = 1;


  public CalculateVertical(RendererContext context, Tree tree) {
    this.picInfo = (PicInfo) context.getPicInfo();
    this.tree = tree;
    this.picDim = ((GraphRendererContext)context).getPicDim();
    this.vLimit = picInfo.getVLimit();
  }

  public void calculateGraph() {
    recPerPartFrame = new int[vLimit + 3];
    recPerPartFrame[0] = 1;
    recPerPartFrame[1] = 1;

    childrenNumber = new int[20];
    childrenNumber[0] = 1;
    childrenNumber[1] = 1;

    TreeNode node = (TreeNode)tree.getRoot();
    iterateForCalcutateGraph(node, 1);
  }

  private void iterateForCalcutateGraph(TreeNode node, int row) {
    ArrayList<Node> nodelist = node.getChildrenList();
    recPerPartFrame[row + 1] = nodelist.size();
    if (row >= 2) childrenNumber[row] = node.getParent().getChildrenList().indexOf(node) + 1;
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
    int yvalue = getYValue(row);
    int xvalue = getXValue(row, recPerPartFrame[row], (childrenNumber[row]) * 2 - 1,node);
		node.setX(xvalue);
		node.setY(yvalue); 
		
//iterate the nodes
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      if (row <= vLimit - 1) { //1.-3. row
        iterateForCalcutateGraph(node, row + 1);
        k = 0;
      }
      if (row == vLimit) { //4.row
        iterateForCalcutateGraph(node, row + 1);
      }
    }
  }

  public int getXValue(int row, int column, int countRec,TreeNode node) {
    //(xpart*count)/(2*columns)-recWid/2: xValue of a rectangle in a partFrame
    // xpart*(countPart-1): says which partFrame
    int recWid = node.getWidth();
    int xvalue = 0;
    int partFrameNumber = getPartFrameNumber(row);
    int partFrameWidth = getPartFrameWidth(row);
    oldRow = row;
    if (row <= vLimit) {
      xvalue = (partFrameWidth * countRec) / (2 * column) - recWid / 2
        + partFrameWidth * (partFrameNumber - 1);
      oldXvalue = xvalue;
      return xvalue + 6;
    } else {
      return oldXvalue + 6;
    }
  }

  public int getYValue(int row) {
    int recHei = recDim[row].getHeight();
    int yvalue = 30 + (row - 1) * picInfo.getDBetweenRows();
    for (int i = 1; i < row; i++) {
      yvalue = yvalue + recDim[i].getHeight();
    }
    if (row == vLimit + 1) {
      yvalue = yvalue + k * (int) (picInfo.getDBetweenRows() * 0.5) + k * recHei;
      k = k + 1;
    }
    return yvalue;
  }

  private int getPartFrameNumber(int row) {
    int partFrameNumber = 0;
    if (row >= 3) {
      for (int i = (row - 3); i <= (row - 1); i++) {
        partFrameNumber = (partFrameNumber + childrenNumber[i]);
        if ((i + 1) != row)
          partFrameNumber = (partFrameNumber - 1)
            * recPerPartFrame[i + 1];
      }
    } else {
      partFrameNumber = 1;
    }
    return partFrameNumber;
  }

  private int getPartFrameWidth(int row) {
    int partFrameWidth = picDim.getWidth();  //width of a partFrame
    for (int i = row - 1; i >= 0; i--) {
      partFrameWidth = partFrameWidth / recPerPartFrame[i];
    }
    return partFrameWidth;
  }
}
