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


package org.radeox.filter.regex;

import org.radeox.api.engine.context.RenderContext;
import org.radeox.filter.FilterSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

/**
 * Base of all filters that look for regular expressions. They are applied one after the other.
 *
 * @author stephan
 */
public abstract class RegexFilter extends FilterSupport {
  /** ^ and $ only match at the beginning and the end of the text. */
  public static final boolean SINGLELINE = false;
  /** ^ and $ match at every line. */
  public static final boolean MULTILINE = true;

  protected record Rule(Pattern pattern, String substitute) {
  }

  protected final List<Rule> rules = new ArrayList<>();

  /** Holds what the wiki text looks like. */
  protected ResourceBundle getInputBundle() {
    return ResourceBundle.getBundle((String) initialContext.get(RenderContext.INPUT_BUNDLE_NAME),
      (Locale) initialContext.get(RenderContext.INPUT_LOCALE));
  }

  /** Holds what the HTML looks like. */
  protected ResourceBundle getOutputBundle() {
    return ResourceBundle.getBundle((String) initialContext.get(RenderContext.OUTPUT_BUNDLE_NAME),
      (Locale) initialContext.get(RenderContext.OUTPUT_LOCALE));
  }

  public void clearRegex() {
    rules.clear();
  }

  public void addRegex(String regex, String substitute) {
    addRegex(regex, substitute, MULTILINE);
  }

  /** The dot matches the end of a line as well. */
  public void addRegex(String regex, String substitute, boolean multiline) {
    rules.add(new Rule(Pattern.compile(regex, Pattern.DOTALL | (multiline ? Pattern.MULTILINE : 0)), substitute));
  }
}
