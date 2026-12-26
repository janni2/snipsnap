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


public class RecDimCalculation{
  protected int recWid[]; 
  private int recHei[]; 
//  private boolean half[];
  private int maxNodeNameLength[];
  private int oldRow = 1;
  
  private FontInfo fontInfo;
  protected PicInfo picInfo;
  protected Graph graph;
  private ImageGraphRenderer renderer;
  private Graphics2D g2;
  private boolean fontDecrease;

  public RecDimCalculation(RendererContext context, Graph graph, Renderer renderer) {
    this.picInfo = (PicInfo) context.getPicInfo();
    this.fontInfo = (FontInfo) context.getFontInfo();
    this.g2 =  ((GraphRendererContext)context).getGraphics();
    this.graph = graph;
    this.renderer=(ImageGraphRenderer)renderer;
  }

  public void calculateRecDims(boolean fontDecrease) { 
    Dim[] recDim = calculate(fontDecrease);  
    for (int i = 1; i <=graph.getDepth(); i++) {
      recDim[i].setWidth(recDim[i].getWidth() + 8);
    }
    new ConverterForTree(graph).convertRecDimToNodeDim(recDim);
  }
  
  public Dim[] calculate(boolean fontDecrease){
   this.fontDecrease = fontDecrease; 
   int startFontSize;
   int startFontAttrSize;
   startFontSize = fontInfo.getFont().getSize();
   startFontAttrSize = fontInfo.getAttributesFont().getSize();

   int numberOfRows = graph.getDepth();
   Dim recDim[] = new Dim[numberOfRows + 1];
   recWid = new int[numberOfRows + 1];
   recHei = new int[numberOfRows + 1];
   maxNodeNameLength=new int[numberOfRows + 1];
   Node node = graph.getRoot();
   recDim = iterateForRecDim(node, 1, recDim,fontDecrease);
   fontInfo.setStartFontSizes(startFontSize, startFontAttrSize);
   return recDim;
  }
  
  public Dim[] iterateForRecDim(Node node, int row, Dim[] recDim,boolean fontDecrease) {
    if(fontDecrease){
      if (oldRow < row) fontInfo.changeFontSize("minus", row, oldRow);
      if (oldRow > row) fontInfo.changeFontSize("plus", row, oldRow);
    }
    ArrayList<Node> nodelist = node.getChildrenList();
    int recWidRow = this.getRecWidRow(node, row);
    int recHeiRow = this.getRecHeiRow(node,row);
    recDim[row] = new Dim(recWidRow + 5, recHeiRow);
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = it.next();
      iterateForRecDim(node, row + 1, recDim,fontDecrease);
    }
    return recDim;
  }

  public int getRecHeiRow(Node node,int row) {
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    recHei[row]= fm.getAscent() * (2 + new Maximum().getMaxAttributes(graph)[row]);
    if (maxNodeNameLength[row]>recWid[row])  recHei[row] = recHei[row] + fm.getAscent();
    oldRow = row;
    return recHei[row];
  }

  public int getRecWidRow(Node node, int row) {
    FontMetrics fm = g2.getFontMetrics(fontInfo.getFont());
    FontMetrics fmAttr = g2.getFontMetrics(fontInfo.getAttributesFont());
    String nodeName = node.getName();
    int space = nodeName.indexOf(32);
    int lengthOfNodeName = fm.stringWidth(nodeName); //length of the nodeName
		int maxLength = nodeNameCompareAttrNames(node, row, fmAttr, lengthOfNodeName,space);
		if ((maxLength == lengthOfNodeName) && (lengthOfNodeName >= recWid[row])) {
	    	if(space == -1){
           recWid[row] = lengthOfNodeName;
        }
        if(space!=-1){
          if(lengthOfNodeName>=renderer.getMaxRecWid(graph,picInfo,row)){ 
            int i = 0;     
            int halfStringLength = nodeName.length()/2;
            int marker = 0;
            int diff=100;
            while(i<nodeName.length()){
               if(nodeName.charAt(i)==32){  
                  if(diff<Math.abs(i-halfStringLength)) break;
                  diff=Math.abs(i-halfStringLength);
                  marker=i;
               }
              i++;
            }
            String partOne = nodeName.substring(0,marker);
            String partTwo = nodeName.substring(marker+1);
            
            if(partOne.length()>partTwo.length()&&recWid[row]<fm.stringWidth(partOne)){
               recWid[row]=fm.stringWidth(partOne);
            }
            if(partOne.length()<partTwo.length()&&recWid[row]<fm.stringWidth(partTwo)){
               recWid[row]=fm.stringWidth(partTwo);
            }
          }
          else{
            recWid[row] = lengthOfNodeName;
          }
        }
		}
    if(maxNodeNameLength[row]<lengthOfNodeName){
       maxNodeNameLength[row]=lengthOfNodeName;
    } 		
    return recWid[row];
  }


  public int nodeNameCompareAttrNames(Node node, int row, FontMetrics fmAttr, int lengthOfNodeName,int space) {
    int maxLength = lengthOfNodeName;
    ArrayList<String> attributes = node.getNameAttributes();
    Iterator<String> iterator = attributes.iterator();
    while (iterator.hasNext()) {
      String nodeAttr = iterator.next();
      int lengthOfAttribute = fmAttr.stringWidth(nodeAttr);
      boolean attrLongerNode = (lengthOfNodeName <= lengthOfAttribute
        && lengthOfNodeName <= renderer.getMaxRecWid(graph,picInfo, row));
      boolean attrLongerNodeHalf = (lengthOfNodeName / 2 <= lengthOfAttribute
        && lengthOfNodeName >= renderer.getMaxRecWid(graph,picInfo, row)
        &&space!=-1);
      boolean attrIsLongest = (attrLongerNode || attrLongerNodeHalf);
      if (attrIsLongest) {
        maxLength = lengthOfAttribute;
        if (recWid[row] < maxLength){
           recWid[row] = maxLength;
         
        }
      }
      if (lengthOfNodeName <= lengthOfAttribute) {
        maxLength = lengthOfAttribute;
        if (recWid[row] < maxLength){
           recWid[row] = maxLength;
           
        }
        
      }
    }
    return maxLength;
  }
}
