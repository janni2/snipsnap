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
package org.snipsnap.graph.dimensions.rec;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.renderer.*;

public class RecDimCalculationVertical extends RecDimCalculation{
  
  private PicInfo picInfo;
  private Tree tree;

  public RecDimCalculationVertical(RendererContext context, Tree tree, Renderer renderer) {
    super(context,tree,renderer);
    this.picInfo=((PicInfo)context.getPicInfo());
    this.tree = tree;
  }

  public void calculateRecDims(boolean fontDecrease) {
    Dim[] recDim = calculate(fontDecrease); //in superclass
    for (int i = 1; i <=graph.getDepth(); i++) {
     recDim[i].setWidth(recDim[i].getWidth() + 8);
    }
    improve(recDim);
    new ConverterForTree(graph).convertRecDimToNodeDim(recDim);
  }
  
  private void improve(Dim[] recDim) {
    int numberOfRows = tree.getDepth();
    if(picInfo.getVLimit()<numberOfRows) {
      int recWidLast = recDim[numberOfRows].getWidth();
      int recWid = recDim[numberOfRows-1].getWidth();
      if (recWidLast > recWid) recDim[numberOfRows-1].setWidth(recWidLast);
    }
  }

}
