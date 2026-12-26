/*
 * This file is part of "SnipSnap Radeox Rendering Engine".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://radeox.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 * --LICENSE NOTICE--
 */

package org.snipsnap.examples;

import org.radeox.filter.FilterSupport;
import org.radeox.filter.context.FilterContext;
import org.radeox.util.Encoder;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.render.filter.context.SnipFilterContext;

/**
 * Shows how to get the snip in a filter. Part of docs/developer-guide.adoc.
 *
 * @author Stephan J. Schmidt
 */
// tag::code[]
public class UserFilter extends FilterSupport {
  public String filter(String input, FilterContext context) {
    Snip snip = ((SnipFilterContext) context).getSnip();
    return Encoder.escape(snip.getMUser()) + " wrote:\n\n" + input;
  }
}
// end::code[]
