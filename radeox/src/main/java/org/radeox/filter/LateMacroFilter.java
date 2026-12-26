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

package org.radeox.filter;

import org.radeox.filter.context.FilterContext;
import org.radeox.macro.LateMacro;
import org.radeox.macro.Macro;

import java.util.regex.MatchResult;

/**
 * Calls the macros that MacroFilter leaves alone, because no filter may touch what they write.
 * It has to be the last filter.
 *
 * @author stephan
 */
public class LateMacroFilter extends MacroFilter {
  protected Macro getMacro(String name) {
    return macros.get(name) instanceof LateMacro macro ? macro : null;
  }

  public void handleMatch(StringBuffer buffer, MatchResult result, FilterContext context) {
    if (getMacro(result.group(1)) != null) {
      super.handleMatch(buffer, result, context);
    } else {
      buffer.append(result.group(0));
    }
  }
}
