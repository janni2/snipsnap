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
package org.snipsnap.graph.graph.uml;

import java.util.ArrayList;

import org.snipsnap.graph.graph.BaseNode;

/*Defines an UML node.*/
public class UMLNode extends BaseNode {
  
	private ArrayList<String> methodList;
	private ArrayList<Connection> associationList;
	private ArrayList<Connection> interfaceList;
	private ArrayList<Connection> extendsList;
	private boolean abstr = false;
	private boolean interf = false;
    
	public UMLNode(String name){
    super(name);
    methodList = new ArrayList<>();
    attributeList = new ArrayList<>();
    associationList = new ArrayList<>();
	  interfaceList = new ArrayList<>();
	  extendsList = new ArrayList<>();
	}
	
	public ArrayList<String> getMethods() {
	  return methodList;
	}
	
	public void addMethod(String method) {
	  methodList.add(method);
	}
	
	public void addAttribute(String attribute, int index) {
	  attributeList.set(index, attribute);
	}
	
	public void removeAttribute(String attribute) {
	  attributeList.remove(attribute);
	}
	
	public ArrayList<Connection> getAssociationList() {
	  return associationList;
	}
	
	public void addAssociation(Connection association) {
	  associationList.add(association);
	}	
	
	public void addExtends(Connection extend) {
	  extendsList.add(extend);
	}
	
	public ArrayList<Connection> getExtendsList() {
	  return extendsList;
	}
	
	public void addInterface(Connection interf) {
	  interfaceList.add(interf);
	}	

	public ArrayList<Connection> getInterfaceList() {
	  return interfaceList;
	}
	
	public void setAbstract(boolean abstr){
		this.abstr = abstr;
	}
	
	public boolean isAbstract(){
		return abstr;
	}
    
	public void setInterface(boolean interf){
		this.interf = interf;
	}
    
	public boolean isInterface(){
		return interf;
	}    
}
