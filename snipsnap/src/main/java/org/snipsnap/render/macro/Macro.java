/*
 *      Copyright 2001-2004 Fraunhofer Gesellschaft, Munich, Germany, for its 
 *      Fraunhofer Institute Computer Architecture and Software Technology
 *      (FIRST), Berlin, Germany
 *      
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package org.snipsnap.render.macro;

import java.io.IOException;
import java.io.Writer;

/**
 * A command in the text of a page, written as {@code {name:parameters}}.
 *
 * @author Stephan J. Schmidt
 */
public abstract class Macro {
  /** The name to call the macro with. */
  public abstract String getName();

  /** What the macro does, for the list of all macros. */
  public String getDescription() {
    return " ";
  }

  /** One entry for each parameter like "1: description", with a question mark in front if it is optional. */
  public String[] getParamDescription() {
    return new String[0];
  }

  /**
   * Writes HTML, so everything that comes from users has to be escaped.
   *
   * @throws IllegalArgumentException with a message for the reader if the parameters are wrong
   */
  public abstract void execute(Writer writer, MacroParameter params) throws IllegalArgumentException, IOException;
}
