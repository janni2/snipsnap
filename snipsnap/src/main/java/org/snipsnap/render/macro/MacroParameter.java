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

import org.snipsnap.api.render.context.SnipRenderContext;

import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;

/**
 * What a macro is called with. Parameters are separated by a bar, they have a number and can have a name as well.
 *
 * @author Stephan J. Schmidt
 */
public class MacroParameter {
  private final SnipRenderContext context;
  private final Map<String, String> params = new HashMap<>();

  /** @param source the text after the colon, or null */
  public MacroParameter(SnipRenderContext context, String source) {
    this.context = context;
    StringTokenizer tokenizer = new StringTokenizer(null == source ? "" : source, "|");
    for (int i = 0; tokenizer.hasMoreTokens(); i++) {
      String token = tokenizer.nextToken();
      params.put(String.valueOf(i), insertValue(token));
      int equals = token.indexOf('=');
      if (equals != -1) {
        params.put(token.substring(0, equals), insertValue(token.substring(equals + 1)));
      }
    }
  }

  public SnipRenderContext getContext() {
    return context;
  }

  /** The number of parameters, those with a name count twice. */
  public int getLength() {
    return params.size();
  }

  /** The parameters like {@code name=value}. */
  public Map<String, String> getNamed() {
    Map<String, String> named = new HashMap<>(params);
    named.keySet().removeIf(key -> key.matches("\\d+"));
    return named;
  }

  /** The parameter with this name, or the one at this position if there is none. */
  public String get(String name, int index) {
    String result = get(name);
    return null == result ? get(index) : result;
  }

  public String get(String name) {
    return params.get(name);
  }

  public String get(int index) {
    return get(String.valueOf(index));
  }

  /** Replaces {@code $name} at the end by the parameter of the request. */
  private String insertValue(String text) {
    int dollar = text.indexOf('$');
    if (dollar == -1) {
      return text;
    }
    Object value = context.getParameters().get(text.substring(dollar + 1));
    return text.substring(0, dollar) + (null == value ? "" : value);
  }
}
