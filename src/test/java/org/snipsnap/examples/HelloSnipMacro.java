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

import org.radeox.util.Encoder;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.render.macro.SnipMacro;
import org.snipsnap.render.macro.parameter.SnipMacroParameter;

import java.io.IOException;
import java.io.Writer;

/**
 * Shows how to get the snip from the context. Part of docs/developer-guide.adoc.
 *
 * @author Stephan J. Schmidt
 */
// tag::code[]
public class HelloSnipMacro extends SnipMacro {
  public String getName() {
    return "hello-snip";
  }

  public void execute(Writer writer, SnipMacroParameter params) throws IOException {
    Snip snip = params.getSnipRenderContext().getSnip();
    writer.write("Hello, my name is " + Encoder.escape(snip.getName()));
  }
}
// end::code[]
