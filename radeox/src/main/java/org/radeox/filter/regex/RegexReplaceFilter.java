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

import org.radeox.filter.context.FilterContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Replaces every match of a regular expression with a text, which can contain groups like $1.
 *
 * @author stephan
 */
public class RegexReplaceFilter extends RegexFilter {
  private static final Logger LOG = LoggerFactory.getLogger(RegexReplaceFilter.class);

  public RegexReplaceFilter() {
  }

  public RegexReplaceFilter(String regex, String substitute) {
    addRegex(regex, substitute);
  }

  public String filter(String input, FilterContext context) {
    String result = input;
    for (Rule rule : rules) {
      try {
        result = rule.pattern().matcher(result).replaceAll(rule.substitute());
      } catch (RuntimeException | StackOverflowError e) {
        // large texts can be too much for a regular expression
        LOG.warn("unable to apply {}", this, e);
      }
    }
    return result;
  }
}
