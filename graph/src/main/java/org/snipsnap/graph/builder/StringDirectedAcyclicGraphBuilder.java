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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;

import org.snipsnap.graph.graph.DirectedGraph;
import org.snipsnap.graph.graph.GraphNode;
import org.snipsnap.graph.graph.Milestone;

public class StringDirectedAcyclicGraphBuilder implements GraphBuilder{
  private static final Logger LOG = LoggerFactory.getLogger(StringDirectedAcyclicGraphBuilder.class);

  
  private String graphString;
  private int parenthesisCounter = 0; //(
  private int bracketCounter = 0; //[
  private String nextOne;
  private GraphNode currentNode;
  private LinkedHashMap<String, GraphNode> nodeMap;
  private GraphNode startNode;
  
  public StringDirectedAcyclicGraphBuilder(String graphString) {
   this.graphString = graphString;
   nodeMap=new LinkedHashMap<>();
 }
   
  public DirectedGraph build(){
    DirectedGraph graph = new DirectedGraph();
    boolean comment = false;
    StringTokenizer stringTok = new StringTokenizer(graphString, "()\t[]<>", true);
    currentNode = new GraphNode("start");
    startNode = currentNode;
    graph.setRoot(currentNode);
    while (stringTok.hasMoreTokens()) {
      nextOne = stringTok.nextToken();
      nextOne = nextOne.trim();
      comment = checkComment(comment);
      if (comment == true) continue;
      if (!(nextOne.equals("\t"))) {
        setParenthesisCounters();
        createDirectedGraph(graph);
      }
    }  
    checkWhosParentless();
    return graph;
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
  
  private void checkWhosParentless(){
    Collection<GraphNode> col = nodeMap.values();
    Iterator<GraphNode> iterator = col.iterator();
    while(iterator.hasNext()){
      GraphNode node = iterator.next();
      if(node.getParentList().size()==0){
        node.addParent(startNode);
        startNode.addChild(node);        
      }
    }
  }
  
 
  private Milestone milestone;
  private boolean stone=false;
  
  
  private void createDirectedGraph(DirectedGraph graph) {
    if (!(nextOne.equals("(") | nextOne.equals(")"))
      && !(nextOne.equals("[") | nextOne.equals("]"))
      && !(nextOne.equals("<") | nextOne.equals(">"))
      && !(nextOne.equals(""))
    ) {
      
      if (bracketCounter == 0&&parenthesisCounter > 1) { 
        if(nextOne.equals("Milestone")){
          milestone = new Milestone(); 
          graph.addMilestone(milestone);
          stone=true;
        }
        else{
          currentNode =new GraphNode(nextOne);
          stone=false;
          nodeMap.put(nextOne,currentNode);
        }
      }
      if (bracketCounter == 1&&stone==false) {
        setAttributesAndParents();
      }
      if (bracketCounter == 1&&stone==true) {
        setMilestoneAttributes();
      }
    }
  }
  
  private void setMilestoneAttributes(){
    if(nextOne.startsWith(":depend:")){
      String name = nextOne.substring(8);
      milestone.addDepend((nodeMap.get(name)));
      if((nodeMap.get(name))==null){
        LOG.debug("node {} does not exist", name);
      }            
    }
    if(nextOne.startsWith(":date:")){
      String date = nextOne.substring(6);
      milestone.setDate(date);
      
    }
  }

  private void setAttributesAndParents() {
    if(nextOne.startsWith(":depend:")){
      String name = nextOne.substring(8);
      GraphNode parent = (nodeMap.get(name));
      try{
        parent.addChild(currentNode);
        currentNode.addParent(parent);
      }
      catch(NullPointerException npe){
        LOG.debug("node {} does not exist", name);
      }
    }
    else{
      currentNode.addAttribute(nextOne);
    }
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
}
