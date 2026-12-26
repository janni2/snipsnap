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

public class PicDimVertical implements PicDim 
{
  private Dim recDim[];
  private PicInfo picInfo;
  private Tree tree;
  private int vLimit; 

  public PicDimVertical( Tree tree, PicInfo picInfo) {
    this.picInfo = picInfo;
    this.tree = tree;
    this.vLimit = picInfo.getVLimit();
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   		  
  }

  public int getHeight() {
    int maxChildren[] = new Maximum().getMaxChildren(tree); 
    int distanceY = picInfo.getDBetweenRows();
    int s = 0;
    for (int i = 1; i < vLimit + 1; i++) {
      s = s + recDim[i].getHeight(); //adds the heights of the rectangles
    }
    int picHeight = (s + distanceY * vLimit + 50);
    if (tree.getDepth() > vLimit) {
      picHeight = picHeight + ((maxChildren[vLimit + 1])
        * (recDim[vLimit + 1].getHeight() + distanceY / 2));
    }
    return picHeight;
  }


  public int getWidth() {
    int maxChildren[] = new Maximum().getMaxChildren(tree);
    int vLimit = picInfo.getVLimit();
    int distanceX = picInfo.getDSameRow();
    int row = vLimit + 1;
    int recWid;
    int recWidPrev;
    do {
      row--;
      recWid = recDim[row].getWidth();
      recWidPrev = recDim[row - 1].getWidth();
      distanceX = distanceX - 1;
    } while (recWidPrev > recWid * maxChildren[row]);

    int picWidth;
    do {
      picInfo.setDSameRow(distanceX);
      picWidth = recWid + distanceX;
      for (int i = row; i > 0; i--) {
        picWidth = picWidth * maxChildren[i];
      }
      distanceX = distanceX - 1;

    } while (picWidth > picInfo.getMaxPicWid() && distanceX > 10);
//		makes the x-distance smaller, if the picWidth is wider than the maximum of picWidth
    return picWidth;
  }
}
