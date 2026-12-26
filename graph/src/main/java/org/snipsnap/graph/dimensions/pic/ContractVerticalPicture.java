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

import org.snipsnap.graph.context.*;
import org.snipsnap.graph.dimensions.*;
import org.snipsnap.graph.graph.*;

public class ContractVerticalPicture {

	private int max = 0;
	private int min = 0;
	private Tree tree;
	private Dim picDim;
  private TreeNode nodeAtMin;
  private TreeNode nodeAtMax;

	public ContractVerticalPicture(Tree tree,RendererContext context){
		this.tree = tree;
		this.picDim = ((GraphRendererContext)context).getPicDim();
	}
	
	public void cutWhiteArea(){
		TreeNode node = (TreeNode)tree.getRoot();
		min=picDim.getWidth();
		setMaxAndMin(node,1);			
		if(tree.getDepth()>=3){	
		 int picWid=max -min+ nodeAtMax.getWidth()+20;
		 picDim.setWidth(picWid);		
		}
		move(node,1);
	}
		
	private void setMaxAndMin(TreeNode node,int row){
		
		ArrayList<Node> nodelist= node.getChildrenList();
		Iterator<Node> iterator = nodelist.iterator();
		while (iterator.hasNext()){
			node = (TreeNode)iterator.next();
			int coord =0;
			coord = node.getX();
			if(coord<min){
				min=coord;
        nodeAtMin=node;
			}
			if(coord>max){
				max=coord;
        nodeAtMax=node;
			}
			setMaxAndMin(node,row+1);
		}
	}
	
	private void move(TreeNode node,int row){
		ArrayList<Node> nodelist= node.getChildrenList();
	  node.setX(node.getX()-min+10);
		Iterator<Node> iterator = nodelist.iterator();
		while (iterator.hasNext()){
			node = (TreeNode)iterator.next();
			move(node,row+1);
		}
	}
}
