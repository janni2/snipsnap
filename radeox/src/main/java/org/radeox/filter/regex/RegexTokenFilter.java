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

import java.util.regex.MatchResult;
import java.util.regex.Matcher;

/**
 * Calls handleMatch() for every match of a regular expression, which writes what replaces it.
 *
 * @author stephan
 */
public abstract class RegexTokenFilter extends RegexFilter {
  private static final Logger LOG = LoggerFactory.getLogger(RegexTokenFilter.class);

  public RegexTokenFilter() {
  }

  public RegexTokenFilter(String regex, boolean multiline) {
    addRegex(regex, "", multiline);
  }

  protected void setUp(FilterContext context) {
  }

  /**
   * @param buffer  write the replacement here
   * @param result  the text that was found
   */
  public abstract void handleMatch(StringBuffer buffer, MatchResult result, FilterContext context);

  public String filter(String input, FilterContext context) {
    setUp(context);
    String result = input;
    for (Rule rule : rules) {
      try {
        Matcher matcher = rule.pattern().matcher(result);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
          matcher.appendReplacement(buffer, "");
          handleMatch(buffer, matcher, context);
        }
        matcher.appendTail(buffer);
        result = buffer.toString();
      } catch (RuntimeException | StackOverflowError e) {
        // large texts can be too much for a regular expression
        LOG.warn("unable to apply {}", this, e);
      }
    }
    return result;
  }
}
