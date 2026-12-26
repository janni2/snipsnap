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

import org.radeox.api.engine.context.InitialRenderContext;

/**
 * Replaces text like RegexReplaceFilter, the regular expression and the replacement come from
 * the bundles, for example radeox_markup.properties: getLocaleKey() + ".match" and ".print".
 *
 * @author Stephan J. Schmidt
 */
public abstract class LocaleRegexReplaceFilter extends RegexReplaceFilter {
  protected abstract String getLocaleKey();

  protected boolean isSingleLine() {
    return false;
  }

  public void setInitialContext(InitialRenderContext context) {
    super.setInitialContext(context);
    clearRegex();
    addRegex(getInputBundle().getString(getLocaleKey() + ".match"),
      getOutputBundle().getString(getLocaleKey() + ".print"), isSingleLine() ? SINGLELINE : MULTILINE);
  }
}
