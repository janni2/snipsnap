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

package org.radeox.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.radeox.filter.context.FilterContext;
import org.radeox.filter.regex.LocaleRegexTokenFilter;
import java.util.regex.MatchResult;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/*
 * Listfilter checks for lists in in its input. These are
 * transformed to output lists, e.g. in HTML. Recognices
 * different lists like numbered lists, unnumbered lists,
 * greek lists, alpha lists etc.
 *
 * @credits nested list support by Davor Cubranic
 * @author stephan
 * @team sonicteam
 * @version $Id: ListFilter.java,v 1.17 2004/04/15 13:56:14 stephan Exp $
 */

public class ListFilter extends LocaleRegexTokenFilter implements CacheFilter {
  private static final Logger LOG = LoggerFactory.getLogger(ListFilter.class);

  private final static Map<Character, String> openList = new HashMap<>();
  private final static Map<Character, String> closeList = new HashMap<>();

  private static final String UL_CLOSE = "</ul>";
  private static final String OL_CLOSE = "</ol>";

  protected String getLocaleKey() {
    return "filter.list";
  }

  protected boolean isSingleLine() {
    return false;
  }

  static {
    openList.put('-', "<ul class=\"minus\">");
    openList.put('*', "<ul class=\"star\">");
    openList.put('#', "<ol>");
    openList.put('i', "<ol class=\"roman\">");
    openList.put('I', "<ol class=\"ROMAN\">");
    openList.put('a', "<ol class=\"alpha\">");
    openList.put('A', "<ol class=\"ALPHA\">");
    openList.put('g', "<ol class=\"greek\">");
    openList.put('h', "<ol class=\"hiragana\">");
    openList.put('H', "<ol class=\"HIRAGANA\">");
    openList.put('k', "<ol class=\"katakana\">");
    openList.put('K', "<ol class=\"KATAKANA\">");
    openList.put('j', "<ol class=\"HEBREW\">");
    openList.put('1', "<ol>");
    closeList.put('-', UL_CLOSE);
    closeList.put('*', UL_CLOSE);
    closeList.put('#', OL_CLOSE);
    closeList.put('i', OL_CLOSE);
    closeList.put('I', OL_CLOSE);
    closeList.put('a', OL_CLOSE);
    closeList.put('A', OL_CLOSE);
    closeList.put('1', OL_CLOSE);
    closeList.put('g', OL_CLOSE);
    closeList.put('G', OL_CLOSE);
    closeList.put('h', OL_CLOSE);
    closeList.put('H', OL_CLOSE);
    closeList.put('k', OL_CLOSE);
    closeList.put('K', OL_CLOSE);
    closeList.put('j', OL_CLOSE);
  }

  public void handleMatch(StringBuffer buffer, MatchResult result, FilterContext context) {
    try {
      BufferedReader reader = new BufferedReader(new StringReader(result.group(0)));
      addList(buffer, reader);
    } catch (Exception e) {
      LOG.warn("ListFilter: unable get list content", e);
    }
  }

  /**
   * Adds a list to a buffer
   *
   * @param buffer The buffer to write to
   * @param reader Input is read from this Reader
   */
  private void addList(StringBuffer buffer, BufferedReader reader) throws IOException {
    char[] lastBullet = new char[0];
    String line = null;
    while ((line = reader.readLine()) != null) {
      // no nested list handling, trim lines:
      line = line.trim();
      if (line.length() == 0) {
        continue;
      }

      int bulletEnd = line.indexOf(' ');
      if (bulletEnd < 1) {
        continue;
      }
      if ( line.charAt(bulletEnd - 1) == '.') {
        bulletEnd--;
      }
      char[] bullet = line.substring(0, bulletEnd).toCharArray();
      // check whether we find a new list
      int sharedPrefixEnd;
      for (sharedPrefixEnd = 0; ; sharedPrefixEnd++) {
        if (bullet.length <= sharedPrefixEnd || lastBullet.length <= sharedPrefixEnd ||
          bullet[sharedPrefixEnd] != lastBullet[sharedPrefixEnd]) {
          break;
        }
      }

      for (int i = sharedPrefixEnd; i < lastBullet.length; i++) {
        buffer.append(closeList.get(lastBullet[i])).append("\n");
      }

      for (int i = sharedPrefixEnd; i < bullet.length; i++) {
        buffer.append(openList.get(bullet[i])).append("\n");
      }
      buffer.append("<li>");
      buffer.append(line.substring(line.indexOf(' ') + 1));
      buffer.append("</li>\n");
      lastBullet = bullet;
    }

    for (int i = lastBullet.length - 1; i >= 0; i--) {
      buffer.append(closeList.get(lastBullet[i]));
    }
  }
}