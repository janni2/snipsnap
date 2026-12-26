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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.renderer.*;

import java.io.*;

import java.util.*;


public class DirectedGraph implements Graph {
  private static final Logger LOG = LoggerFactory.getLogger(DirectedGraph.class);

    private GraphNode root;
    private int rowCounter;
    private int depth = -1;
    private int[] maxChildren;
    private int[] maxAttributes;
    private ArrayList<Milestone> milestoneList = new ArrayList<>();

    public DirectedGraph() {
    }

    public DirectedGraph(GraphNode root) {
        this.root = root;
    }

    public Node getRoot() {
        return root;
    }

    public void setRoot(Node root) {
        this.root = (GraphNode) root;
    }

    public void addMilestone(Milestone milestone) {
        milestoneList.add(milestone);
    }

    public ArrayList<Milestone> getMilestoneList() {
        return milestoneList;
    }

    public String toString() {
        // return new StringRenderer() ...
        // .render(this);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
		GraphRendererContext context = new GraphRendererContext();

        try {
            (new StringRenderer()).render(this, out, context);
            out.close();
        } catch (IOException e) {
            LOG.warn("unable to write the diagram", e);
        }

        return out.toString();
    }

    public int getDepth() {
        // Caching, dangerous because DirectedGraph could
        // be changed
        if (-1 == depth) {
            GraphNode node = root;
            int currentDepth = 0;
            depth = getDepth(node, currentDepth + 1);
        }

        return depth;
    }

    public int getDepth(GraphNode node, int currentDepth) {
        List<Node> children = node.getChildrenList();

        if (0 == children.size()) {
            return currentDepth;
        } else {
            int max = 0;
            Iterator<Node> iterator = children.iterator();

            while (iterator.hasNext()) {
                GraphNode child = (GraphNode) iterator.next();
                int childDepth = getDepth(child, currentDepth + 1);

                if (max < childDepth) {
                    max = childDepth;
                }
            }

            return max;
        }
    }
}
