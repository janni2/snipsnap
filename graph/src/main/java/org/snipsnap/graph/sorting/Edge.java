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
package org.snipsnap.graph.sorting;

/* An edge is a relation between two nodes of the UML graph. The nodes of 
 * the UML graph are numbered all the way through. An edge is defined by 
 * two numbers - its source node number and its destination node number.*/

public class Edge {
    
    private int i; //source node number
    private int j; //destination node number
    
    public Edge(int i, int j){
      this.i=i;
      this.j=j;
    }
    
 /*Gets the number of the source node.*/
    public int getI(){
      return i;
    }

/*Gets the number of the destination node.*/    
    public int getJ(){
      return j;
    }
    
}
