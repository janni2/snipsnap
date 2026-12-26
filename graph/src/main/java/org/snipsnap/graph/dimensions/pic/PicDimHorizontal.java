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
package org.snipsnap.graph.dimensions.pic;

import java.util.*;

import org.snipsnap.graph.context.PicInfo;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;

public class PicDimHorizontal implements PicDim {
  private Dim recDim[];
  private PicInfo picInfo;
  private Tree tree;
  private int vLimit;
  private int rowCounter;

  public PicDimHorizontal( Tree tree, PicInfo picInfo) {
    this.picInfo = picInfo;
    this.tree = tree;
    this.vLimit = picInfo.getVLimit();
    this.rowCounter = tree.getDepth();
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);  
  }

  public int getHeight() {
    int picHeight = 20;
    int[] h = new int[rowCounter + 1];
    iterate((TreeNode)tree.getRoot(), 1, h);
    for (int i = 1; i <= rowCounter; i++)
      picHeight = picHeight + h[i];
    return picHeight;
  }

  private void iterate(TreeNode node, int row, int[] h) {
    ArrayList<Node> nodelist = node.getChildrenList();
    int nodeListSize = 1;
    int recHeiPrev = 1;
    if (row > 1) {
      nodeListSize = node.getParent().getChildrenList().size();
      recHeiPrev = recDim[row - 1].getHeight();
    }
    int childrenSize = nodelist.size();
    int distanceY = picInfo.getDSameRow();
    int recHei = recDim[row].getHeight();

    if (childrenSize == 0) {
      if (nodeListSize * (recHei + distanceY) < recHeiPrev) {
        h[row] = h[row] + recHeiPrev - nodeListSize * (recHei + distanceY) + distanceY;
      }
      h[row] = h[row] + recHei + distanceY;
    }
    if (childrenSize > 0) {
      h[row] = h[row] + distanceY;
    }
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      iterate(node, row + 1, h);
    }
  }

  public int getWidth() {
    int maxChildren[] = new Maximum().getMaxChildren(tree);
    int picWidth;
    int distanceX = picInfo.getDBetweenRows() + 1;
    do {
      distanceX--;
      if (distanceX % 2 == 1) distanceX--;
      int s = 0;
      for (int i = 1; i <= rowCounter; i++) {
        s = s + recDim[i].getWidth();//adds the widths of the rectangles
      }
      picWidth = (s + distanceX * (rowCounter));
    } while (picWidth > picInfo.getMaxPicWid() && distanceX > 20);
    picInfo.setDBetweenRows(distanceX);
    return picWidth + 10;
  }
}
