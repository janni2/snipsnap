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

import java.util.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;

public class CalculateExplorer implements Calculate {
  private PicInfo picInfo;
  private Tree tree;
  private Dim[] recDim;

  private int yv = 20;
  private int oldRow = 1;
  private int childrenNumber[];
  private int[] recPerPartFrame; //number of rectangles per row per partFrame
  private int[] yvals;

  public CalculateExplorer(RendererContext context,  Tree tree) {
    this.picInfo = (PicInfo) context.getPicInfo();
    this.tree = tree;
  }

  public void calculateGraph() {
    recPerPartFrame = new int[tree.getDepth() + 2];
    recPerPartFrame[0] = 1;
    recPerPartFrame[1] = 1;

    childrenNumber = new int[20];
    childrenNumber[0] = 1;
    childrenNumber[1] = 1;

    yvals = new int[tree.getDepth() + 2];
    for (int i = 0; i < yvals.length; i++) yvals[i] = 20;

    TreeNode node =(TreeNode) tree.getRoot();
    iterateForCalcutateGraph(node, 1);
  }

  private void iterateForCalcutateGraph(TreeNode node, int row) {
    ArrayList<Node> nodelist = node.getChildrenList();
    recPerPartFrame[row + 1] = nodelist.size();
    if (row >= 2) childrenNumber[row] = node.getParent().getChildrenList().indexOf(node) + 1;
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
    int yvalue = getYValue(row);
    int xvalue = getXValue(row,node);
    node.setX(xvalue);
    node.setY(yvalue);
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      iterateForCalcutateGraph(node, row + 1);
    }
  }

  public int getXValue(int row, TreeNode node) { 	
    int xvalue = 10;
    for (int i = 1; i < row; i++) {
      xvalue = (int) (xvalue + recDim[i].getWidth() - 0.25 * recDim[i].getWidth());
    }
    return xvalue;
  }

  public int getYValue(int row) {
    int distanceY = picInfo.getDSameRow();
    int recHei = recDim[row].getHeight();
    if (oldRow > row) {

      boolean t = false;
      int k = oldRow;
      int j = oldRow - 1;
      for (int i = oldRow; i >= row + 1; i--) {
        if (yvals[k] + recDim[k].getHeight() < yvals[j] + recDim[j].getHeight()) {
          yv = yvals[j] + recDim[j].getHeight() + distanceY * 2;
          t = true;
          k--;
        }
        j--;
      }
      if (t == false) yv = yv + recDim[oldRow].getHeight() + distanceY * 2;
    }
    if (oldRow == row && (row != 1)) yv = yv + recHei + distanceY;
    if (oldRow < row) yv = yv + recDim[oldRow].getHeight() + distanceY;
    yvals[row] = yv;
    oldRow = row;
    return yv;
  }
}
