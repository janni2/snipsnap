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

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;


public class PicDimMindMap implements PicDim {

  private Dim recDim[];
  private PicInfo picInfo;
  private Tree tree;

  public PicDimMindMap(Tree tree, PicInfo picInfo) {
    this.picInfo = picInfo;
    this.tree = tree;
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
  }

  public int getHeight() {
    int maxChildren[] = new Maximum().getMaxChildren(tree);
    int rowCounter = tree.getDepth();
    int distanceY = picInfo.getDSameRow();
    int row = rowCounter + 1;
    int recHei;
    int recHeiPrev;
    do {
      row--;
      recHei = recDim[row].getHeight();
      recHeiPrev = recDim[row - 1].getHeight();
    } while (recHeiPrev > recHei * maxChildren[row]);
    int picHeight = recHei + distanceY;
    for (int i = row; i > 0; i--) {
      picHeight = picHeight * maxChildren[i];
    }
    return picHeight;
  }

  public int getWidth() {
    int maxChildren[] =new Maximum().getMaxChildren(tree);
    int rowCounter = tree.getDepth();
    int picWidth;
    int distanceX = picInfo.getDBetweenRows() + 1;
    do {
      distanceX--;
      int s = 0;
      for (int i = 1; i <= rowCounter; i++) {
        s = s + recDim[i].getWidth();//adds the widths of the rectangles
      }
      picWidth = (s + distanceX * (rowCounter - 1));
    } while (picWidth > picInfo.getMaxPicWid() && distanceX > 20);
    picInfo.setDBetweenRows(distanceX);
    if(maxChildren[2]!=1)picWidth*=2;
    return picWidth;
  }
}
