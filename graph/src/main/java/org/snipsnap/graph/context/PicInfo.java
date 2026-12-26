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

public class PicInfo implements Info{
  private int vLimit; //until this number the nodes appear horizontal, after then vertical
  private int maxPicWid; //the most possible width of the image
  private int dSameRow; //the distance between the rectangles horizontal dX
  private int dbetweenRows; //the distance between the rectangles vertical dY


 public PicInfo() {
    this.vLimit = 3;
    this.maxPicWid = 500;
    this.dSameRow = 15;
    this.dbetweenRows = 25;
  }

  public int getVLimit() {
    return vLimit;
  }

  public void setVLimit(int vLimit) {
    this.vLimit = vLimit;
  }

  public int getMaxPicWid() {
    return maxPicWid;
  }

  public void setMaxPicWid(int maxPicWid) {
    this.maxPicWid = maxPicWid;
  }

  public int getDSameRow() {
    return dSameRow;
  }

  public void setDSameRow(int distanceX) {
    this.dSameRow = distanceX;
  }

  public int getDBetweenRows() {
    return dbetweenRows;
  }

  public void setDBetweenRows(int distanceY) {
    this.dbetweenRows = distanceY;
  }

 
}
