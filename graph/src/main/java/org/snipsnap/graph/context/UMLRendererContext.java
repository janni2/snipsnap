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
 
package org.snipsnap.graph.context;

import java.awt.Graphics2D;

import org.snipsnap.graph.dimensions.Dim;

/* Stores and manages the FontInfo (fonts of the image), the PicInfo 
 * (distances between nodes), the size of the image and the graphics object.*/
public class UMLRendererContext implements RendererContext { 
	
  private Info fontInfo;
  private Info picInfo;
  private Dim picDim;
  private Graphics2D g;
	
  public UMLRendererContext(){
    fontInfo = new FontInfoUML();
  	picInfo = new PicInfoUML();
  } 
  
  public void setFontInfo(FontInfoUML fontInfo) {
	 this.fontInfo = fontInfo;
  }

  public Info getFontInfo() {
	 return fontInfo;
  }

  public void setPicInfo(PicInfoUML picInfo) {
	 this.picInfo = picInfo;
  }

  public Info getPicInfo() {
	 return picInfo;
  }
  
  public void setPicDim(Dim picDim) {
	 this.picDim = picDim;
  }

  public Dim getPicDim() {
	 return picDim;
  }
  
  public void setGraphics(Graphics2D g) {
   this.g = g;
  }
 
  public Graphics2D getGraphics() {
   return g;
  }


}
