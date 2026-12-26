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

import org.radeox.util.Encoder;

import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;

/**
 * Base of macros that show text as it is, like {code}. Characters which later filters would
 * take for wiki text are replaced by entities.
 *
 * @author stephan
 */
public abstract class Preserved extends BaseLocaleMacro {
  private final Map<String, String> special = new HashMap<>();
  private String specialString = "";

  protected void addSpecial(char c) {
    specialString += c;
    special.put(String.valueOf(c), Encoder.toEntity(c));
  }

  protected String replace(String source) {
    StringBuilder result = new StringBuilder();
    StringTokenizer tokenizer = new StringTokenizer(source, specialString, true);
    String previous = "";
    while (tokenizer.hasMoreTokens()) {
      String current = tokenizer.nextToken();
      // &# is the beginning of an entity
      if (special.containsKey(current) && !previous.endsWith("&")) {
        current = special.get(current);
      }
      result.append(current);
      previous = current;
    }
    return result.toString();
  }
}
