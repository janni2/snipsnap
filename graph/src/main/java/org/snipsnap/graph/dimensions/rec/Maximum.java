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

import org.snipsnap.graph.graph.*;

public class Maximum {

  private int[] maxAttributes;
  private int[] maxChildren;
  
  public Maximum(){}  
  
  public int[] getMaxChildren(Graph graph){
		int rows = graph.getDepth();
		int[] maxChildren = new int[rows + 2];
		maxChildren[1] = 1;
		this.maxChildren = iterateForChild(graph.getRoot(), 1, maxChildren);
    return maxChildren;
  }
  
  public int[] getMaxAttributes(Graph graph){
		int rows = graph.getDepth();
		int[] maxAttributes = new int[rows + 2];
		this.maxAttributes = iterateForAttributes(graph.getRoot(), 1, maxAttributes);
    return maxAttributes;
  }

  private int[] iterateForChild(Node node, int row, int[] maxChildren) {
    ArrayList<Node> nodelist = node.getChildrenList();
    int size = nodelist.size();
    if (maxChildren[row + 1] < size) {
      maxChildren[row + 1] = size;
    }
    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = it.next();
      iterateForChild(node, row + 1, maxChildren);
    }
    return maxChildren;
  }

  public int[] iterateForAttributes(Node node, int row, int[] maxAttributes) {
    ArrayList<Node> nodelist = node.getChildrenList();
    ArrayList<String> attributeList = node.getNameAttributes();
    int size = attributeList.size();
    if (maxAttributes[row] < size)
      maxAttributes[row] = size;

    Iterator<Node> it = nodelist.iterator();
    while (it.hasNext()) {
      node = it.next();
      iterateForAttributes(node, row + 1, maxAttributes);
    }
    return maxAttributes;
  }

}
