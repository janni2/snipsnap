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
package org.snipsnap.graph.builder;

import org.snipsnap.graph.graph.Node;
import org.snipsnap.graph.graph.Tree;
import org.snipsnap.graph.graph.TreeNode;

import java.util.StringTokenizer;

//import org.snipsnap.graph.graph.Node;
//import org.snipsnap.graph.graph.Tree;
//import org.snipsnap.graph.graph.TreeNode;

public class StringTreeBuilder implements TreeBuilder {

  private String treeString;
  private int parenthesisCounter = 0;
  private int bracketCounter = 0;
  private String nextOne;

  public StringTreeBuilder(String treeString) {
    this.treeString = treeString;
  }

  public Tree build() {
    Tree tree = new Tree();
    Node[] nodes = new TreeNode[20];
    boolean comment = false;
    StringTokenizer stringTok = new StringTokenizer(treeString, "()\t[]<>", true);

    while (stringTok.hasMoreTokens()) {
      nextOne = stringTok.nextToken();
      nextOne = nextOne.trim();
      comment = checkComment(comment);
      if (comment == true) continue;
      if (!(nextOne.equals("\t"))) {
        setParenthesisCounters();
        createTree(tree, nodes);
      }
    }
    return tree;
  }

  private boolean checkComment(boolean comment) {
    if (nextOne.equals("<")) {
      comment = true;
    }
    if (nextOne.equals(">")) {
      comment = false;
    }
    return comment;
  }

  private void setParenthesisCounters() {
    if (nextOne.equals("(")) {
      parenthesisCounter++;
    }
    if (nextOne.equals(")")) {
      parenthesisCounter--;
    }
    if (nextOne.equals("[")) {
      bracketCounter++;
    }
    if (nextOne.equals("]")) {
      bracketCounter--;
    }
  }

  private void createTree(Tree tree, Node[] nodes) {
    if (!(nextOne.equals("(") | nextOne.equals(")"))
            && !(nextOne.equals("[") | nextOne.equals("]"))
            && !(nextOne.equals("<") | nextOne.equals(">"))
            && !(nextOne.equals(""))
            ) {

      if (bracketCounter == 0) {
        createNode(tree, nodes);
      }
      if (bracketCounter == 1) {
        nodes[parenthesisCounter].addAttribute(nextOne);
      }
    }
  }


  private void createNode(Tree tree, Node[] nodes) {
    if (nodes[1] == null) {
      nodes[1] = new TreeNode(nextOne);
      tree.setRoot((TreeNode) nodes[1]);
    }
    if (parenthesisCounter > 1) {
      nodes[parenthesisCounter] =
              new TreeNode(nextOne, (TreeNode) nodes[parenthesisCounter - 1]);
      nodes[parenthesisCounter - 1].addChild(nodes[parenthesisCounter]);
    }
  }


}
