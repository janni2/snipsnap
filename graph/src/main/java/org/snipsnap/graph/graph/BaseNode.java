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

public abstract class BaseNode implements Node {
    private String name;
    private ArrayList<Node> nodelist;
    protected ArrayList<String> attributeList = new ArrayList<>();
    private int x;
    private int y;
    private int height;
    private int width;

    public BaseNode(String name) {
        this(name,new ArrayList<>());
    }

    public BaseNode(String name, ArrayList<Node> nodelist) {
        this.name = name;
        this.nodelist = nodelist;
    }

    public ArrayList<String> getAttributeList() {
        return attributeList;
    }

    public String getAttribute(String name) {
        String result = null;
        name = ":" + name;

        Iterator<String> iterator = attributeList.iterator();

        while (iterator.hasNext()) {
            String attribute = iterator.next();

            if (attribute.startsWith(name)) {
                result = attribute.substring(name.length() + 1);
            }
        }

        return result;
    }
    
    public void removeAttributes(){
      attributeList = new ArrayList<>();
    }

    public ArrayList<String> getNameAttributes() {
        ArrayList<String> namelist = new ArrayList<>();
        Iterator<String> iterator = attributeList.iterator();

        while (iterator.hasNext()) {
            String s = iterator.next();

            if (!(s.startsWith(":"))) {
                namelist.add(s);
            }
        }

        return namelist;
    }

    public void addAttribute(String attribute) {
        attributeList.add(attribute);
    }
    
    public void addAttributeList(ArrayList<String> attributes){
      Iterator<String> iterator = attributes.iterator();
      while(iterator.hasNext()){
        String str = iterator.next();
        addAttribute(str);
      }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ArrayList<Node> getChildrenList() {
        return nodelist;
    }

    public void addChild(Node node) {
        nodelist.add(node);
    }
    
    public void addChildrenList(ArrayList<Node> childrenList) {
      Iterator<Node> iterator = childrenList.iterator();
      while(iterator.hasNext()){
        Node node = (BaseNode)iterator.next();
        nodelist.add(node);
      }   
    }
    
    public void removeChild(Node node) {
      nodelist.remove(node);
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public String toString() {
        String attributesString = "";
        String children = "";

        // first toString all attributes
        if (getAttributeList().size() > 0) {
            Iterator<String> iterator = getAttributeList().iterator();

            while (iterator.hasNext()) {
                attributesString = attributesString + "[" +
                    iterator.next() + "]";
            }
        } else {
            attributesString = "";
        }

        // second toString all children nodes
        if (nodelist != null) {
            Iterator<Node> it = nodelist.iterator();

            while (it.hasNext()) {
                TreeNode node = (TreeNode) it.next();
                children = children + " (" + node + ")";
            }
        }

        return name + attributesString + children;
    }
}
