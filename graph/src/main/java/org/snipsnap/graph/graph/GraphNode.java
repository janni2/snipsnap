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

import java.util.*;


public class GraphNode extends BaseNode {
    private ArrayList<GraphNode> parentList;
    private int level;

    //public GraphNode() {}
    public GraphNode(String name) {
        this(name, new ArrayList<>(), new ArrayList<>());
    }

    public GraphNode(String name, ArrayList<GraphNode> parentList) {
        this(name, new ArrayList<>(), parentList);
    }

    public GraphNode(String name, ArrayList<Node> nodelist, ArrayList<GraphNode> parentList) {
        super(name, nodelist);
        this.parentList = parentList;
    }

    public ArrayList<GraphNode> getParentList() {
        return parentList;
    }

    public void addParent(GraphNode node) {
        parentList.add(node);
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getLevel() {
        return level;
    }
}
