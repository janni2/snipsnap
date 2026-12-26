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

import org.snipsnap.graph.context.*;

public abstract class BaseConnection implements Connection {
  
  private String role;
  private UMLNode fromWhom;
  private UMLNode toWhom;
  private String multi;
    
  public BaseConnection(UMLNode fromWhom, UMLNode toWhom, String text, String multi) {
    this.fromWhom = fromWhom;
    this.toWhom = toWhom;
    this.role = text;
    this.multi = multi;
  }
    
  public String getMultiplicity() {
    return multi;
  }

  public String getRole() {
    return role;
  }

  public UMLNode getStartNode() {
    return fromWhom;
  }

  public UMLNode getEndNode() {
    return toWhom;
  }
  
  public abstract void draw(UMLRendererContext umlContext,String direction);
}
