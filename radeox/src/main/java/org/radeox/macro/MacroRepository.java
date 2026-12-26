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

import org.radeox.api.engine.context.InitialRenderContext;
import org.radeox.util.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All macros listed in META-INF/services/org.radeox.macro.Macro.
 *
 * @author Stephan J. Schmidt
 */
public class MacroRepository extends PluginRepository<Macro> {
  private static MacroRepository instance;

  private final List<Macro> macros = Service.providers(Macro.class);

  private MacroRepository() {
  }

  public static synchronized MacroRepository getInstance() {
    if (null == instance) {
      instance = new MacroRepository();
    }
    return instance;
  }

  /** The macros only know their names after this, they come from the bundle of the context. */
  public void setInitialContext(InitialRenderContext context) {
    Map<String, Macro> byName = new HashMap<>();
    for (Macro macro : macros) {
      macro.setInitialContext(context);
      byName.put(macro.getName(), macro);
    }
    plugins = byName;
  }
}
