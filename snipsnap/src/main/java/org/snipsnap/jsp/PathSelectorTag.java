/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002-2004 Stephan J. Schmidt, Matthias L. Jugel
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
package org.snipsnap.jsp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.util.Encoder;
import org.snipsnap.util.ResourceManager;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.JspWriter;
import jakarta.servlet.jsp.tagext.TagSupport;
import java.io.IOException;


/*
 * Tag creates .
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class PathSelectorTag extends TagSupport {
  private static final Logger LOG = LoggerFactory.getLogger(PathSelectorTag.class);

  String parent = null;
  String selected = null;

  public int doStartTag() throws JspException {
    if (null != parent ) {
      try {
        JspWriter out = pageContext.getOut();
        String[] elements = parent.split("/");
        out.write("<select name=\"parent\" size=\"1\"");
        if ("".equals(parent)) {
          out.write(" disabled=\"disabled\"");
        }
        out.write(">");
        out.write("<option value=\"\">");
        out.write(ResourceManager.getString("i18n.messages", "snip.path.noparent"));
        out.write("</option>");
        String path = "";
        String value = "";
        for (int i = 0; i < elements.length; i++) {
          String element = elements[i];
          if (i !=0 ) {
            path = path + " > ";
            value = value + "/";
          }
          path = path + element;
          value = value + element;
          out.write("<option value=\"" + Encoder.escapeAttribute(value) + "\"");
          if(value.equals(selected)) {
            out.write(" selected=\"selected\"");
          }
          out.write(">");
          out.write(Encoder.escape(path));
          out.write("</option>");
        }
        out.write("</select>");
      } catch (IOException e) {
        LOG.warn("doStartTag in PathTag", e);
      }
    }
    return super.doStartTag();
  }

  public void setParentName(String parent) {
    this.parent = parent;
  }

  public void setSelected(String selected) {
    this.selected = selected;
  }
}
