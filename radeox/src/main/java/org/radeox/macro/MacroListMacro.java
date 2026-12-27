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

package org.radeox.macro;

import org.radeox.macro.parameter.MacroParameter;
import org.radeox.util.i18n.ResourceManager;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/*
 * MacroListMacro displays a list of all known macros of the EngineManager
 * with their name, parameters and a description.
 *
 * @author Matthias L. Jugel
 * @version $Id: MacroListMacro.java,v 1.11 2004/05/11 12:17:21 leo Exp $
 */

public class MacroListMacro extends BaseMacro {
  private static final String BUNDLE = "radeox_messages";

  public String getName() {
    return "list-of-macros";
  }

  public String getDescription() {
    return getString("description");
  }

  private static String getString(String key) {
    return ResourceManager.getString(BUNDLE, "macro.macrolist." + key);
  }

  public void execute(Writer writer, MacroParameter params)
      throws IllegalArgumentException, IOException {
    if (params.getLength() == 0) {
      appendTo(writer);
    } else {
      throw new IllegalArgumentException("MacroListMacro: number of arguments does not match");
    }
  }

  public Writer appendTo(Writer writer) throws IOException {
    List<Macro> macroList = MacroRepository.getInstance().getAll();
    writer.write("<table class=\"wiki-table\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">\n");
    writer.write("<tr><th>");
    writer.write(getString("title.macro"));
    writer.write("</th>");
    writer.write("<th>");
    writer.write(getString("title.parameters"));
    writer.write("</th>");
    writer.write("<th>");
    writer.write(getString("title.description"));
    writer.write("</th></tr>\n");
    for (Macro macro : macroList) {
      writer.write("<tr>");
      writer.write("<td>");
      writer.write(macro.getName());
      writer.write("</td><td>");
      String[] params = macro.getParamDescription();
      if (params.length == 0) {
        writer.write("<i>");
        writer.write(getString("noparams"));
        writer.write("</i>");
      } else {
        for (int i = 0; i < params.length; i++) {
          String parameter = params[i].trim();
          // display missing resources in RED
          if(parameter.startsWith("???") && parameter.endsWith("???")) {
            writer.write("<div class=\"error\">");
            writer.write(parameter);
            writer.write("</div>");
          } else if (parameter.startsWith("?")) {
            writer.write(parameter.substring(1));
            writer.write(" <i>");
            writer.write(getString("optional"));
            writer.write("</i>");
          } else {
            writer.write(params[i]);
          }
          writer.write("<br/>");
        }
      }
      writer.write("</td><td>");
      writer.write(macro.getDescription());
      writer.write("</td></tr>\n");
    }
    writer.write("</table>");
    return writer;
  }
}
