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

import java.awt.*;

/*Manages the fonts of the uml graph image.*/

public class FontInfoUML extends FontInfo{
  private Font font; //font of the class name
  private Font fontAttributes; //font of the attribute names, methode names,.. 
 
/*Constructor with the default fonts.*/ 
  public FontInfoUML() {
    this.font  = new Font("Helvetica", Font.BOLD, 12);
    this.fontAttributes = new Font("Helvetica", Font.PLAIN, 10);
  }

  public Font getFont() {
    return font;
  }
  
  public String getFontName(){
    return font.getName();
  }
  
  public void setFont(Font font) {
    this.font = font;
  }
  
  public void setFont(String fontName, int face, int size) {
    setFont(new Font(fontName, face,size));
  }
  
  public Font getAttributesFont() {
    return fontAttributes;
  }

  public void setAttributesFont(Font fontAttributes) {
    this.fontAttributes = fontAttributes;
  }
  
  public void setAttributesFont(String fontName, int face, int size) {
     setAttributesFont(new Font(fontName, face,size));
  }
}
