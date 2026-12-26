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

import java.util.*;
import java.awt.*;

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;
import org.snipsnap.graph.renderer.*;

public class HarmonyTree{

  private PicInfo picInfo;
  private FontInfo fontInfo;
  private Graphics2D g2;
  private Tree tree;
  private Dim recDim[];
  private boolean ready[];
  private int oldWids[];
  private boolean halvedPrev[];
  private boolean halvedNow[];
  private int oldRow = 1;
  private int rowCounter;
  private TreeNode lastNode;
  private Dim picDim;
  private ImageGraphRenderer renderer;

  public HarmonyTree(RendererContext context, Tree tree, Renderer renderer) {
   this.picInfo = (PicInfo) context.getPicInfo();
   this.fontInfo =((FontInfo)context.getFontInfo());
   this.picDim = ((GraphRendererContext)context).getPicDim();
   this.g2 = ((GraphRendererContext)context).getGraphics();
   this.tree = tree;
   this.rowCounter = tree.getDepth();
   this.renderer = (ImageGraphRenderer)renderer;
  }

  public void iterateForHarmony() {
		int maxPicWid = picInfo.getMaxPicWid();
	  int picWid = picDim.getWidth();  
	  if (maxPicWid > picWid){
			picDim.setWidth(maxPicWid);
	  }
	  else{
			picInfo.setMaxPicWid(picWid);
	  }
    ConverterForTree convert = new ConverterForTree(tree);
    recDim=convert.convertNodeDimToRecDim(tree.getRoot(),1);   
    ready = new boolean[tree.getDepth() + 1];
    halvedPrev = new boolean[rowCounter + 1];
    halvedNow = new boolean[rowCounter + 1];
    oldWids = new int[rowCounter + 1];
    int startFontSize = fontInfo.getFont().getSize();
    int startFontAttrSize = fontInfo.getAttributesFont().getSize();
		for (int i = 1; i <= rowCounter; i++){
			 oldWids[i] = recDim[i].getWidth();
		}
    iterate((TreeNode)tree.getRoot(),1,recDim);
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    for (int i = 1; i <= rowCounter; i++) {
      if (halvedPrev[i] == true && halvedNow[i] == false) {
        recDim[i].setHeight(recDim[i].getHeight() - fm.getAscent());
      }
    }
    fontInfo.setStartFontSizes(startFontSize, startFontAttrSize);
    convert.convertRecDimToNodeDim(recDim);
	 // setNodeDim((TreeNode)tree.getRoot(),1);
  }
  
  private void iterate(TreeNode node, int row, Dim[] recDim) {
    if (oldRow < row) fontInfo.changeFontSize("minus", row, oldRow);
    if (oldRow > row) fontInfo.changeFontSize("plus", row, oldRow);
    ArrayList<Node> nodelist = node.getChildrenList();
    Iterator<Node> it = nodelist.iterator();
    int maxChildren = new Maximum().getMaxChildren(tree)[row];
    int vLimit = picInfo.getVLimit();
    int sisters = 1;
    if (row > 1) sisters = node.getParent().getChildrenList().size();
    if (ready[row] == false && maxChildren == sisters) makeWider(row, node);
    oldRow = row;
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    int nodeStringLength = fm.stringWidth(node.getName());
    if (nodeStringLength >= oldWids[row] - 8) halvedPrev[row] = true;
    if (nodeStringLength >= node.getWidth() - 8) halvedNow[row] = true;
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      iterate(node, row + 1, recDim);
    }
  }

  private void makeWider(int row, TreeNode node) {
    int tmp = node.getWidth();
    int recWid = node.getWidth();
    int recHei = node.getHeight();
    ready[row] = true;
    int maxPlace = renderer.getMaxRecWid(tree,picInfo, row)- 8;
    if (maxPlace >= recWid && recWid < recHei * 1.7) {
      tmp = (int) (recHei * 1.7);
      while (maxPlace < tmp) tmp--;
    }
    recDim[row].setWidth(tmp);
  }
}
