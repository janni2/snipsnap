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
package org.snipsnap.graph.graph;

import java.util.Iterator;
import java.util.List;


public class Tree implements Graph {
    private Node root;
    private int rowCounter;
    private int depth = -1;
    private int[] maxChildren;
    private int[] maxAttributes;

    public Tree() {
    }

    public Tree(Node root) {
        this.root = root;
    }

    public Node getRoot() {
        return (TreeNode) root;
    }

    public void setRoot(Node root) {
        this.root = (TreeNode) root;
    }

    public int getDepth() {
        // Caching, dangerous because Tree could
        // be changed
        if (-1 == depth) {
            Node node = root;
            int currentDepth = 0;
            depth = getDepth(node, currentDepth + 1);
        }

        return depth;
    }

    public int getDepth(Node node, int currentDepth) {
        List<Node> children = node.getChildrenList();

        if (0 == children.size()) {
            return currentDepth;
        } else {
            int max = 0;
            Iterator<Node> iterator = children.iterator();

            while (iterator.hasNext()) {
                TreeNode child = (TreeNode) iterator.next();
                int childDepth = getDepth(child, currentDepth + 1);

                if (max < childDepth) {
                    max = childDepth;
                }
            }

            return max;
        }
    }
}
