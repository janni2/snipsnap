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

import java.util.*;
import org.snipsnap.graph.graph.uml.*;

/* Chops up a String into piece parts (classes, attributes, 
 * operations, associations) and builds a object tree from them. */
public class StringUMLBuilder implements UMLBuilder {

  private String umlString;
  private int bracketCounter = 0;
  private String nextOne;
  private UMLNode node;
  private StringTokenizer stringTok;
  private UMLGraph umlGraph;

  public StringUMLBuilder(String umlString) {
    this.umlString = umlString;
  }

/* Creates graphs, attributes and connections (associations, ..) objects 
 * from a string.*/
  public UMLGraph build() {
	  umlGraph = new UMLGraph();
    boolean comment = false;
    stringTok = new StringTokenizer(umlString, "[]$§", true);
    while (stringTok.hasMoreTokens()) {
      nextOne = stringTok.nextToken();
      nextOne = nextOne.trim();
      comment = checkComment(comment);
      if (comment){
      	 continue;
      }
      setBracketCounter();
      createGraph();
    }
    BuildConnection bc = new BuildConnection(umlGraph);
    bc.getConnections();
    return umlGraph;
  }


/* A comment starts with "$" and ends with "§". The text inside 
 * these signs is not considered.*/
  private boolean checkComment(boolean comment) {
    if (nextOne.equals("$")) {
      comment = true;
    }
    if (nextOne.equals("§")) {
      comment = false;
    }
    return comment;
  }

/*Counts the brackets.*/
  private void setBracketCounter() {
    if (nextOne.equals("[")) {
      bracketCounter++;
    }
    if (nextOne.equals("]")) {
      bracketCounter--;
    }
  }

/* Creates node objects and adds the attriutes and methods
 * to the current node.*/
  private void createGraph() {
    if (!(nextOne.equals("[") | nextOne.equals("]"))) {
      if (bracketCounter == 0) {
        createNode(umlGraph);
      } else {
        addAttributesAndMethods();
      }
    }
  }
  
  /* Adds the attributes and methods to the current node. 
   * A method has a left parenthesis in its name. An attribute not. */
	private void addAttributesAndMethods() {
    if (nextOne.indexOf("(") != -1) {   
		  String param = nextOne.substring(nextOne.indexOf("(")+1,nextOne.indexOf(")"));
		  if(param.length()>0) param+=",";
			String paramNew="";
			  while(param.indexOf(",")!=-1&&param.length()>0){
		 	    String p1=param.substring(0,param.indexOf(","));
			    int indSharpe = p1.indexOf("#");
		      //change the "#0..1" into "[0..1]"
			    if (indSharpe != -1 && indSharpe !=0) {
				    String firstPart=p1.substring(0,indSharpe);
				    String lastPart=p1.substring(indSharpe+1);
				    p1= firstPart+"["+ lastPart + "]";
			    }				
			    paramNew+=p1+",";
			    param=param.substring(param.indexOf(",")+1);
		    }
		    if(paramNew.length()>0) paramNew=paramNew.substring(0,paramNew.length()-1);
				String beforeParanthesis = nextOne.substring(0,nextOne.indexOf("(")+1);
				String betweenParanthesis = paramNew.substring(0,paramNew.length());
				String afterParenthesis = nextOne.substring(nextOne.indexOf(")"),nextOne.length());
		    String m=beforeParanthesis+betweenParanthesis+afterParenthesis;
	 	    node.addMethod(m);
   } 
   else {
	   if (!(nextOne.startsWith(")"))) {
		    node.addAttribute(nextOne); 
	   }
   }
	}

/* Creates new node object.
 * If a node has no attributes and no methods it is not choped up. So
 * this method choped up chained nodes.*/
  private void createNode(UMLGraph umlGraph) {
  	if(nextOne.length()>1){
	    nextOne = nextOne.substring(2);
	    StringTokenizer strTok = new StringTokenizer(nextOne, "()", false);
		  while (strTok.hasMoreTokens()) {
		    String newNodeText = strTok.nextToken();
		    newNodeText = newNodeText.trim();
		    newNodeCreation(umlGraph,newNodeText);
      }	  
  	}
  }

/*Creates a new node.*/
	private void newNodeCreation(UMLGraph umlGraph,String newNodeText) {
      String nodeText = newNodeText;
      String classKind="";
      int i = newNodeText.indexOf("<");
      if (i != -1) {
        nodeText = newNodeText.substring(0, i);
        classKind = newNodeText.substring(i + 2, newNodeText.length() - 2);
      }
      if(newNodeText.length()>0){
        node = new UMLNode(nodeText);
        umlGraph.addNode(node);
      }
      if(classKind.equals("abstract"))node.setAbstract(true); 
      if(classKind.equals("interface")) node.setInterface(true);
	}
}
