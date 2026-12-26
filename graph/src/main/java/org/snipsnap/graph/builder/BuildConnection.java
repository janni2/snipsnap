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
import org.snipsnap.graph.graph.uml.*;

/* Creates the different kind of connections (association, aggregation, 
 * implementation, extension,...).*/

public class BuildConnection {
  private static final Logger LOG = LoggerFactory.getLogger(BuildConnection.class);

	
	 private UMLGraph umlGraph;
	
	 public BuildConnection(UMLGraph umlGraph){
	 		this.umlGraph = umlGraph;
	 }
	 
	/* Goes through the node list of the UML graph and examine the attribute
	 * list of each node, if there are "wrong" attributes, i.e. if there are 
	 * connections (associations, extensions, implementations). */
	 public void getConnections() {
	   LinkedHashMap<String, UMLNode> nodeMap = umlGraph.getNodeList();
	   Collection<UMLNode> nodeList = nodeMap.values();
	   Iterator<UMLNode> iterator = nodeList.iterator();
	   while (iterator.hasNext()) {
		 		UMLNode node = iterator.next();
		 		ArrayList<String> attributeList = node.getAttributeList();
		   	getAssociations(nodeMap, node, attributeList);
		 		getExtensions(nodeMap, node, attributeList);
		 		getImplementations(nodeMap, node, attributeList);
	   }
	 }

	/* Goes through the attribute list of the current node and removes the ":implements" attributes 
	 * from this list, creates a connection object (interface) and put it into the association list. */
	 private void getImplementations(LinkedHashMap<String, UMLNode> nodeMap, UMLNode node, ArrayList<String> attributeList) {
	   for (int i = 0; i < attributeList.size(); i++) {
		 String attr = attributeList.get(i);
		 if (attr.startsWith(":implements")) {
		   String toWhom = attr.substring(":implements".length() + 1);
		   UMLNode nd = nodeMap.get(toWhom);
		   if (nd == null) {
			 		LOG.debug("interface {} is unknown", toWhom);
		   } 
		   else {
			 		Connection ass = new Interface(node, nd, "", "");
					node.addInterface(ass);
		   }
		   node.removeAttribute(attr);
		   i--;
		 }
	   }
	 }

   /* Goes through the attribute list of the current node and removes the ":extends" attributes 
	* from this list, creates a connection object (extension) and put it into the association list. */
	 private void getExtensions(LinkedHashMap<String, UMLNode> nodeMap, UMLNode node, ArrayList<String> attributeList) {
	   for (int i = 0; i < attributeList.size(); i++) {
		 String attr = attributeList.get(i);
		 if (attr.startsWith(":extends")) {
		   String toWhom = attr.substring(":extends".length() + 1);
		   UMLNode nd = nodeMap.get(toWhom);
		   if (nd == null) {
			 		LOG.debug("superclass {} is unknown", toWhom);
		   } 
		   else {
			 		Connection ass = new Extension(node, nd, "", "");
					node.addExtends(ass);
		   }
		   node.removeAttribute(attr);
		   i--;
		 }
	   }
	 }

	 /* Goes through the attribute list of the current node and looks for associations.
	  * If it has found an association, it creates a connection object and put it into 
	  * the association list. */
	 private void getAssociations(LinkedHashMap<String, UMLNode> nodeMap,UMLNode node, ArrayList<String> attributeList) {
		for (int i = 0; i < attributeList.size(); i++) {
			 String attrString = attributeList.get(i);
			 int colon = attrString.indexOf(":");
			 String  toWhom = attrString.substring(colon + 1);
			 int indSharpe = toWhom.indexOf("#");
			 String multi = "";
			 String multiForDesc = "";
			 if (indSharpe != -1) {
			   multi = toWhom.substring(indSharpe + 1);
			   multiForDesc = "[" + multi + "]";
			   toWhom = toWhom.substring(0, indSharpe);
			 }
			 if(colon==-1) colon=0;
			 String name = attrString.substring(0, colon);
			 if (nodeMap.containsKey(toWhom)) {
				 createAssociation(nodeMap,node,i,toWhom,multi,multiForDesc,name);
			 }
			 else{
			   //change the "#0..1" into "[0..1]
			   node.addAttribute(name + ":" + toWhom + multiForDesc, i);
			 }
		 }
	 }

 /* Creates the different association types depending on the kind of symbol behind the 
	* attribute name.*/
	 private void createAssociation(LinkedHashMap<String, UMLNode> nodeMap,UMLNode node,int i,String toWhom,
									  String multi,String multiForDesc,String description) {
		 UMLNode nd = nodeMap.get(toWhom);         
		 Connection ass = null;
		 if (description.endsWith(">")) {
		   description = description.substring(0, description.length() - 1);
		   ass = new DirectedAssociation(node, nd, description, multi);
		 } else if (description.endsWith("|")) {
		   description = description.substring(0, description.length() - 1);
		   ass = new Aggregation(node, nd, description, multi);
		 } else if (description.endsWith("&")) {
		   description = description.substring(0, description.length() - 1);
		   ass = new Composition(node, nd, description, multi);
		 } else {
		   ass = new Association(node, nd, description, multi);
		 }
		 node.addAttribute(description + ":" + toWhom + multiForDesc, i);
		 node.addAssociation(ass);
	 }

}
