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

//import java.awt.*;

import java.util.*;

import org.snipsnap.graph.context.PicInfo;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;

public class PicDimExplorer implements PicDim {
  private Dim recDim[];
  private PicInfo picInfo;
  private Tree tree;
  private int vLimit;
  private int rowCounter;
  private int oldRow = 1;
  private int picHeightTmp = 0;

  public PicDimExplorer( Tree tree, PicInfo picInfo) {
    this.picInfo = picInfo;
    this.tree = tree;
    this.vLimit = picInfo.getVLimit();
    this.rowCounter = tree.getDepth();
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
  }

  public int getHeight() {
    iterate((TreeNode)tree.getRoot(), 1);
    int picHeight = 20 + picHeightTmp;
    return picHeight;
  }

  private void iterate(TreeNode node, int row) {

    ArrayList<Node> nodelist = node.getChildrenList();
    oldRow = row;
    picHeightTmp = picHeightTmp + recDim[row].getHeight() + picInfo.getDSameRow();
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      iterate(node, row + 1);
    }
    if (oldRow > row) picHeightTmp = picHeightTmp + picInfo.getDSameRow();
  }

  public int getWidth() {
    int picWidth = 10;
    for (int i = 1; i <= rowCounter - 1; i++){
    	 picWidth = picWidth + (int) (0.75 * recDim[i].getWidth());
    }
    picWidth = picWidth + recDim[rowCounter].getWidth();
    return picWidth + 10;
  }
}
