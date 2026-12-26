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
import org.snipsnap.graph.dimensions.rec.*;
import org.snipsnap.graph.graph.*;

public class ContractRecsForVertical{
	
	private Tree tree;
	private Dim [] recDim;
	private PicInfo picInfo;
	
 // private TreeNode lastNode;
	private int last;
	private int current;
	private boolean visited=false;
	private TreeNode parentNode;
	private int counter;
	private int f=2;
	private int vLimit;
	
	public ContractRecsForVertical(Tree tree,RendererContext context){
		this.tree=tree;
		this.picInfo=((PicInfo)context.getPicInfo());
		this.vLimit=picInfo.getVLimit();
	}
	
	public void contractGraph(){
		TreeNode root = (TreeNode)tree.getRoot();
		int numberOfRows = tree.getDepth();
    recDim=new ConverterForTree(tree).convertNodeDimToRecDim(tree.getRoot(),1);   
		counter = vLimit;
 //   lastNode = root;
		iterateForNoChildren(root,1);
		for(int i=numberOfRows;i>1;i--){
			iterateForParents(root,1);
			counter--;
		}	
	}
 
  public void iterateForNoChildren(TreeNode treeNode,int row){  
      if(row==2) f=2;
      ArrayList<Node> nodelist= treeNode.getChildrenList();
      Iterator<Node> iterator = nodelist.iterator();
      while (iterator.hasNext()){
        TreeNode node = (TreeNode)iterator.next();   
        if((row+1)!=vLimit&&node.getChildrenList().size()!=0){
        
          iterateForNoChildren(node,row+1);     
        }
        else{
          if((row+1)<=vLimit){      
            current =node.getX(); //
            if(visited==true && current>last){ 

         /*     while(lastNode.getParent().getX()+lastNode.getParent().getWidth()
               >lastNode.getX()+lastNode.getWidth()
               &&!(lastNode.getParent().equals(tree.getRoot()))
               && !(lastNode.getParent().equals(node.getParent()))){
                 lastNode = lastNode.getParent();
              }
              last=lastNode.getX()+lastNode.getWidth(); */
              int diff = current-last-picInfo.getDSameRow()*f;
              int move=current-diff;
              node.setX(move); //
              if((row+1)==vLimit){
                for(int i=0;i<node.getChildrenList().size();i++){
                  TreeNode nd = (TreeNode)node.getChildrenList().get(i);
                  nd.setX(move);              
                }
              }
            }            
            last=node.getX()+recDim[row+1].getWidth(); //
          //  lastNode = node;
            if(visited==false) visited=true;
            f=1;          
          }       
        }

      }

    }
  
  
	
  public void iterateForParents(TreeNode root,int row){
      ArrayList<Node> nodelist= root.getChildrenList();
      Iterator<Node> iterator = nodelist.iterator();
      while (iterator.hasNext()){   
        TreeNode node = (TreeNode)iterator.next();
        if((row+1)!=counter){       
          iterateForParents(node,row+1);        
        }
        else{
          if(!(node.getParent().equals(parentNode))){
            parentNode = node.getParent();
            setParentInMiddleOfChildren(parentNode,row);          
          }
        }     
      }
    }
		
	private void setParentInMiddleOfChildren(TreeNode node,int row ){
		int childrenSize = node.getChildrenList().size();
		int coord_firstChild=0;
		int coord_lastChild=0;
		int middle=0;	
		coord_firstChild  = ((TreeNode)node.getChildrenList().get(0)).getX()+recDim[row+1].getWidth();
		coord_lastChild = ((TreeNode)node.getChildrenList().get(childrenSize-1)).getX();
		middle = (coord_lastChild+coord_firstChild)/2;
		node.setX(middle-recDim[row].getWidth()/2);		
	}
}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	