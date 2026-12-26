/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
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
import org.snipsnap.api.snip.SnipLink;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.JspWriter;
import jakarta.servlet.jsp.tagext.TagSupport;
import java.io.IOException;

public class ImageTag extends TagSupport {
  private static final Logger LOG = LoggerFactory.getLogger(ImageTag.class);

  private String ext = null;
  private String name = null;
  private String alt = null;
  private String root = null;

  public int doStartTag() throws JspException {
    JspWriter out = pageContext.getOut();
    try {
      if(null == root) {

      SnipLink.appendImage(out, name, alt, ext);
      } else {
        SnipLink.appendImageWithRoot(out, SnipLink.getSpaceRoot()+"/" + root, name, alt, ext, null);
      }
    } catch (IOException e) {
      LOG.warn("error writing image tag for {}", name);
    }
    return SKIP_BODY;
  }

  public void setExt(String ext) {
    this.ext = ext;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setAlt(String alt) {
    this.alt = alt;
  }

  public void setRoot(String root) {
    this.root = root;
  }
}
