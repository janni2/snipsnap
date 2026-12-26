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

import java.util.ArrayList;
import java.util.Iterator;
import org.snipsnap.graph.dimensions.Dim;
import org.snipsnap.graph.graph.*;

public class ConverterForTree implements Converter {
  
  public Dim[] recDim;
  public Tree tree;
  
  public ConverterForTree(Graph graph){
    this.tree = (Tree)graph;
  }

  public Dim[] convertNodeDimToRecDim(Node node, int row){
    recDim=new Dim[tree.getDepth()+1];
    setRecDim((TreeNode)node,row);
    return recDim;
  }
  
  public void convertRecDimToNodeDim(Dim[] recDim){
    setNodeDim(tree.getRoot(),1,recDim);   
  }
  
  private void setNodeDim(Node node, int row,Dim[] recDim){
   node.setWidth(recDim[row].getWidth());
   node.setHeight(recDim[row].getHeight());
   ArrayList<Node> nodelist = node.getChildrenList();
   Iterator<Node> it = nodelist.iterator();
   while (it.hasNext()) {
     node = it.next();
     setNodeDim(node,row+1,recDim);
   }
  }
  
  private void setRecDim(TreeNode node,int row){
     recDim[row]= new Dim();
     recDim[row].setWidth(node.getWidth());
     recDim[row].setHeight(node.getHeight());
     ArrayList<Node> nodelist = node.getChildrenList();
     Iterator<Node> iterator = nodelist.iterator();
     while(iterator.hasNext()){
       node =(TreeNode)iterator.next();
         setRecDim(node,row+1);
     }
    }
 }
