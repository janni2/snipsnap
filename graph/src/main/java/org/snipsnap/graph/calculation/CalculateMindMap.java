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
import org.snipsnap.graph.dimensions.rec.Maximum;
import org.snipsnap.graph.graph.Tree;
import org.snipsnap.graph.graph.TreeNode;

public class CalculateMindMap implements Calculate {
  private PicInfo picInfo;
  private Tree tree;
  private Dim picDim;
  private Dim[] recDim;

  private int oldYvalue = 0;
  private int yv = 10;
  private int oldRow = 1;
  private int k = 0;
  private int sisterNumber[];
  private int[] recPerPartFrame; //number of rectangles per row per partFrame
  private boolean sign = false; //false=minus; true=plus
  private TreeNode lastNode;

  public CalculateMindMap(RendererContext context, Tree tree) {
    this.picInfo = (PicInfo) context.getPicInfo();
    this.tree = tree;
    this.picDim = ((GraphRendererContext)context).getPicDim();
  }
  
  public void calculateGraph() {
    recPerPartFrame = new int[tree.getDepth() + 2];
    recPerPartFrame[0] = 1;
    recPerPartFrame[1] = 1;

    sisterNumber = new int[20];
    sisterNumber[0] = 1;
    sisterNumber[1] = 1;

    TreeNode node = (TreeNode)tree.getRoot();
    iterateForCalcutateGraph(node, 1);
  }
 
  private void iterateForCalcutateGraph(TreeNode node, int row) {

    ArrayList<Node> nodelist = node.getChildrenList();
    setCounters(node, row, nodelist);        
	  paintNodeAndLines(node, row);
	
//	  iterate the nodes
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = (TreeNode) it.next();
      iterateForCalcutateGraph(node, row + 1);
    }
  }

	private void setCounters(TreeNode node, int row, ArrayList<Node> nodelist) {
		recPerPartFrame[row + 1] = nodelist.size();
		if(row==1) recPerPartFrame[row + 1]=recPerPartFrame[row + 1]/2; 
		if(row>1){
			int sisterSize=node.getParent().getChildrenList().size();
			int sisterNr = node.getParent().getChildrenList().indexOf(node);
			if(row==1) recPerPartFrame[row + 1]=recPerPartFrame[row + 1]/2; 
			if (row >= 2) sisterNumber[row] = sisterNr + 1;
			if(row==2 && sisterNumber[row]==sisterSize/2+1 && sisterSize%2!=0) recPerPartFrame[row]+=1;		
			if(row==2 && sisterNumber[row]>=sisterSize/2+1)sisterNumber[row]-=sisterSize/2;  
			if(row==2 && sisterNr==sisterSize/2)sign=true;
		}
	}
	
	private void paintNodeAndLines(TreeNode node, int row) {
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
		int yvalue = getYValue(row, recPerPartFrame[row], (sisterNumber[row]) * 2 - 1) ;
	  int xvalue = getXValue(row,sign,node);
	  node.setX(xvalue);
	  node.setY(yvalue/*-recDim[row].getHeight()/2*/); 
	 }

  private int getXValue(int row,boolean sign,TreeNode node) {
    int xvalue =5;
    if(new Maximum().getMaxChildren(tree)[2]!=1)  xvalue+=picDim.getWidth()/2-tree.getRoot().getWidth()/2;
    
    setLastNode((TreeNode)tree.getRoot(),1,row-1);
	  if(sign==true){
		  xvalue = xvalue+(row - 1) * picInfo.getDBetweenRows();
		  for (int i = 1; i < row; i++) {
		    xvalue = xvalue + recDim[i].getWidth();
		  }
	  }
    if(sign==false){
		  xvalue = xvalue -(row - 1) * picInfo.getDBetweenRows();
		  for (int i = 2; i <= row; i++) {
		    xvalue = xvalue - recDim[i].getWidth();
		  }
    }
    return xvalue;
  }
  
  private void setLastNode(TreeNode node,int row,int stoppRow){ 
  ArrayList<Node> nodelist = node.getChildrenList();
	  Iterator<Node> iterator = nodelist.iterator();
	  if(row==stoppRow){
		   lastNode =  node;		
	  }
	  while(iterator.hasNext()){
	  node = (TreeNode)iterator.next();		
		  setLastNode(node,row+1,stoppRow);
	  }
  }

  private int getYValue(int row, int column, int countRec) {
    //(partFrameHeight * countRec) / (2 * column) - recHei / 2 : yValue of a rectangle in a partFrame
    // partFrameHeight * (partFrameNumber - 1): says which partFrame
    int recHei = recDim[row].getHeight();
    int yvalue = 0;
    int partFrameNumber = getPartFrameNumber(row);
    int partFrameHeight = getPartFrameHeight(row);
    yvalue = (partFrameHeight * countRec) / (2 * column)
      - recHei / 2 + partFrameHeight * (partFrameNumber - 1);
    oldYvalue = yvalue;
    oldRow = row;
    return yvalue;
  }

  private int getPartFrameNumber(int row) {
    int partFrameNumber = 0;
    if (row >= 3) {
      for (int i = (row - 3); i <= (row - 1); i++) {
        partFrameNumber = (partFrameNumber + sisterNumber[i]);
        if ((i + 1) != row) partFrameNumber = (partFrameNumber - 1) * recPerPartFrame[i + 1];
      }
    } else {
      partFrameNumber = 1;
    }
    return partFrameNumber;
  }

  private int getPartFrameHeight(int row) {
    int partFrameHeight = picDim.getHeight();  //width of a partFrame
    for (int i = row - 1; i >= 0; i--) {
      partFrameHeight = partFrameHeight / recPerPartFrame[i];
    }
    return partFrameHeight;
  }
}
