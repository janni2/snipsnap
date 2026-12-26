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

import java.awt.*;
import java.awt.geom.*;
import java.util.*;

import org.snipsnap.graph.graph.uml.*;

/* This class implements a sorting algorithm. This algorithm tests all
 * possible orders of the nodes and takes the one with the
 * minimum of crossings. 
 * 
 * ATTENTION!!! This algorithm does only work for maximal nine nodes.
 * */

public class TryAllOrders implements SortingAlgorithm{

  /** With 9 nodes it takes seconds, with 10 and more it does not work at all. */
  private static final int MAX_NODES = 8;

  private UMLGraph graph;
  private LinkedHashMap<String, UMLNode> nodeList = new LinkedHashMap<>();
  private Point leftTopCorner ;
  private Point rightBottomCorner;

  public TryAllOrders(UMLGraph graph) {
    this.graph = graph;
  }

/* First the nodes (vertices) are numbered all the way through and 
 * a vertex list and a edge list is created. Then a matrix, which 
 * consists of all possible orders is build, whereas not the 
 * whole matrix is build at once, but a part of it (a submatrix). 
 * For each order the number of crossings of the lines (edges) are 
 * counted. If the number is zero, the searching for a order is breaked
 * off and the current order is set. If all orders are tested, i.e. all 
 * submatrices are build and no order has zeros crossings, the one with 
 * the lowest number of crossing is taken.*/
  public  void sortNodes() {
    if (graph.getNodeList().size() > MAX_NODES) {
      return;
    }
    LinkedHashMap<String, String> numberList = createVertexList();
    ArrayList<Edge> edgeList = createEdgeList(numberList);
    int n=numberList.size();
    int A[][] = new int[faculty(n)][n];
    int index=1;
    int i = 0;
	int crossings=0;
	LinkedHashMap<String, String> crossingList = new LinkedHashMap<>();
    while(index<=numberList.size()){
       int B[][] =  createPossibilitiesMatrix(numberList,index);
       ArrayList<Line2D> lineList=new ArrayList<>();
       i=0;
       while (i<faculty(n-1)){   
       	  int iNormal=(index-1)*faculty(n-1)+i;
          A[iNormal]=B[i];         
          LinkedHashMap<String, Point> points = createGridPoints(numberList,B[i]); 
          lineList = createLineList(points, edgeList);
          Intersection inter = new Intersection(rightBottomCorner, leftTopCorner,n);
          crossings = inter.checkIntersection(lineList);
          if(crossings==0) break;
          else crossingList.put(crossings+"",(iNormal)+"");
          i++;
       }      
       if(crossings==0) break;      
       index++;    
    }
    if(i==faculty(n-1)){ 
      i = getLowestCrossingOpportunity(crossingList);
    }
    resort(A[i]);
  }
 
/*Creates a vertex list (node list), i.e. each node gets a number.*/ 
  private LinkedHashMap<String, String> createVertexList() {
	LinkedHashMap<String, UMLNode> nodeMap = graph.getNodeList();
	Collection<UMLNode> coll = nodeMap.values();
	Iterator<UMLNode> iterator = coll.iterator();
	LinkedHashMap<String, String> numberList = new LinkedHashMap<>();
	int i = 1;
	while (iterator.hasNext()) {
	  UMLNode node = iterator.next();
	  numberList.put(node.getName(), i + "");
	  nodeList.put(i+"",node);
	  i++;
	}
	return numberList;
  }

/* Creates an edge list, in which stand, which edge (assosication, extension) 
 * runs from which node number to which node number. Each edge is only once in
 * this list, i.e. edges which are equal apart from that their start and end 
 * point are the other way around, appears only once. */  
  private ArrayList<Edge> createEdgeList(LinkedHashMap<String, String> numberList) {
	LinkedHashMap<String, UMLNode> nodeMap = graph.getNodeList();
	Collection<UMLNode> coll = nodeMap.values();
	Iterator<UMLNode> iterator = coll.iterator();
	ArrayList<Edge> edgeList = new ArrayList<>();
	while (iterator.hasNext()) {
	  UMLNode node = iterator.next();
	  ArrayList<Connection> assList = node.getAssociationList();
	  Iterator<Connection> iteratorAss = assList.iterator();
	  while (iteratorAss.hasNext()) {
		Connection con = iteratorAss.next();
		if (!(con.getClass().equals(org.snipsnap.graph.graph.uml.Interface.class))) {
		  UMLNode startNode = (con.getStartNode());
		  int s = Integer.parseInt(numberList.get(startNode.getName()));
		  UMLNode endNode = (con.getEndNode());
		  int e = Integer.parseInt(numberList.get(endNode.getName()));
		  Iterator<Edge> iteratorEdge = edgeList.iterator();
		  Edge edge = new Edge(s, e);
		  boolean add = true;
		  while (iteratorEdge.hasNext()) {
			Edge eddy = iteratorEdge.next();
			if (eddy.getI() == e && eddy.getJ() == s) {
			  	add = false;
			  	break;
			}
		  }
		  if (add == true) {
			edgeList.add(edge);
		  }
		}
	  }
	}
	return edgeList;
  }
 
/* Creates the matrix of all possible orders columnwise. 
 * In each row stands another order of nodes. */ 
  private int[][] createPossibilitiesMatrix(LinkedHashMap<String, String> numberList, int startNumber){  
    int n = numberList.size();
    int m  = faculty(n);
    int A[][] = new int[m][n];
    String [] s = new String[m];
    for(int i = 0; i<m;i++) s[i]="";
    int change = m;
    int div = n;
    for(int i = 0;i<n;i++){
      int f=1;
      change = change/div--;
      int nodeNumber=1;
      if(i==0) nodeNumber=startNumber;
      for(int j=0;j<faculty(n-1);j++){
        if(j==change*f){
           nodeNumber++; f++;
        }
        if(nodeNumber>=numberList.size()+1) nodeNumber=1;
        String nN = nodeNumber+"";
        while (s[j].indexOf(nN)!=-1){
          nodeNumber++;
          if(nodeNumber>=numberList.size()+1) nodeNumber=1;
          nN = nodeNumber+"";
        }
        s[j]=s[j]+nN;
      }
    }
    for(int i = 0; i<faculty(n-1);i++){//M 
      for(int j=0;j<n;j++){
        A[i][j]=Integer.parseInt(s[i].substring(j,j+1));
      }
    }
    return A;
  }
  
  private int faculty(int n){
    return (n>0)?n*faculty(n-1):1;
  }

/*Each node is assigned a point of a 3*3 raster according to the current node order. */  
  private LinkedHashMap<String, Point> createGridPoints(LinkedHashMap<String, String> numberList, int[]A) {
	int size = numberList.size();
	int xCounter = 0;
	int yCounter = 0;
	int number=2;
	if(numberList.size()>=5) number=3;
	LinkedHashMap<String, Point> pointMap = new LinkedHashMap<>();
    Point pt = new Point(0,0);
	for (int i = 0; i < size; i++) {
	  pt = new Point(1+xCounter,1+ yCounter);
	  pointMap.put(A[i] + "", pt);          
	  xCounter++;
	  if (xCounter == number) {
		xCounter = 0;
		yCounter++;
	  }
	}
	rightBottomCorner = pt;
	leftTopCorner = new Point(1,1);
	return pointMap;
  }
 
/* Creates the line objects according to the position of the nodes
 * of the current node order. */ 
  private ArrayList<Line2D> createLineList(LinkedHashMap<String, Point> points, ArrayList<Edge> edgeList) {
	ArrayList<Line2D> lineList = new ArrayList<>();
	for (int i = 0; i < edgeList.size(); i++) {
	  Edge edge = edgeList.get(i);
	  int e = edge.getI();
	  int s = edge.getJ();
	  Line2D line = new Line2D.Double(points.get(e + ""), points.get(s + ""));
	  lineList.add(line);
	}
	return lineList;
  }
 
/* Sets the nodes in the nodelist of the UMLGraph object according to
 * the computed best node order. */
  private void resort(int [] bestOrder){
	LinkedHashMap<String, UMLNode> copyNodeList = new LinkedHashMap<>();
	LinkedHashMap<String, UMLNode> nodeMap = graph.getNodeList();
	nodeMap.clear();
	for(int i = 0; i<bestOrder.length;i++){
	  UMLNode node = nodeList.get(bestOrder[i]+"");
	  graph.addNode(node);
	}
  }

/*Gets the order, which has the lowest number of crossings*/
  private int getLowestCrossingOpportunity(LinkedHashMap<String, String> crossingList) {
	int j=0;   
	while (crossingList.get(j+"")==null){       
		j++;
	}
	String opportunity = crossingList.get(j+"");
	int i = Integer.parseInt(opportunity);
	return i;
  }
}
