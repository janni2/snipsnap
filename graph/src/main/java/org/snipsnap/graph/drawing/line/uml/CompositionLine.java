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
 
package org.snipsnap.graph.drawing.line.uml;

import java.awt.*;
import org.snipsnap.graph.context.*;
import org.snipsnap.graph.graph.uml.*;

/* Draws the composition. Its a line with a filled rhombus at its end. So it
 * is nearly the same like a Aggregation (unfilled rhombus).*/
public class CompositionLine extends AggregationLine{
  public void drawLines(UMLRendererContext umlContext,Connection con, String direction){ 
    super.drawLines(umlContext,con,direction);
    Graphics2D g2 = umlContext.getGraphics();
    g2.fill(gpRhombus);
  }
}
