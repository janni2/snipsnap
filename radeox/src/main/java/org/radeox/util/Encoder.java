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


package org.radeox.util;


import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * Escapes and encodes Strings for web usage
 *
 * @author stephan
 * @version $Id: Encoder.java,v 1.8 2004/09/06 19:25:33 leo Exp $
 */

public class Encoder {
  private final static String DELIMITER = "&\"'<>[]";
  private final static Pattern SAFE_PROTOCOL = Pattern.compile(
    "\\s*(https?|ftps?|sftp|mailto|news|nntp|ircs?|file|tel):", Pattern.CASE_INSENSITIVE);
  private final static Pattern RELATIVE_URL = Pattern.compile(
    "[^:&/?#]*([/?#].*)?", Pattern.DOTALL);
  private final static Pattern ENTITY = Pattern.compile("&(#?[0-9a-fA-F]+);");
  private final static Map<String, String> ESCAPED_CHARS = new HashMap<>();

  static {
    ESCAPED_CHARS.put("&", toEntity('&'));
    ESCAPED_CHARS.put("\"", toEntity('"'));
    ESCAPED_CHARS.put("'", toEntity('\''));
    ESCAPED_CHARS.put(">", toEntity('>'));
    ESCAPED_CHARS.put("<", toEntity('<'));
    ESCAPED_CHARS.put("[", toEntity('['));
    ESCAPED_CHARS.put("]", toEntity(']'));
  }

  /**
   * Encoder special characters that may occur in a HTML so it can be displayed
   * safely.
   * @param str the original string
   * @return the escaped string
   */
  public static String escape(String str) {
    StringBuffer result = new StringBuffer();
    StringTokenizer tokenizer = new StringTokenizer(str, DELIMITER, true);
    while(tokenizer.hasMoreTokens()) {
      String currentToken = tokenizer.nextToken();
      if(ESCAPED_CHARS.containsKey(currentToken)) {
        result.append(ESCAPED_CHARS.get(currentToken));
      } else {
        result.append(currentToken);
      }
    }
    return result.toString();
  }

  /**
   * Makes text from a page safe for an attribute. Entities the author wrote are kept.
   *
   * @param str the text, may be null
   * @return the text without characters that end the attribute
   */
  public static String escapeAttribute(String str) {
    if (null == str) {
      return "";
    }
    return str.replace("\"", "&#34;").replace("'", "&#39;").replace("<", "&#60;").replace(">", "&#62;");
  }

  /**
   * Makes the address of a link safe. Addresses like javascript:... run code in the browser
   * of everybody who follows the link, so only known protocols and relative addresses are allowed.
   *
   * @param url the address as written in the page
   * @return the address for the attribute href
   * @throws IllegalArgumentException if the address is not allowed
   */
  public static String escapeUrl(String url) {
    if (null == url) {
      return "";
    }
    // an entity in front of the path could hide a colon, for example javascript&#58;
    if (!SAFE_PROTOCOL.matcher(url).lookingAt() && !RELATIVE_URL.matcher(url).matches()) {
      throw new IllegalArgumentException("address is not allowed: " + escapeAttribute(url));
    }
    return escapeAttribute(url);
  }

  public static String unescape(String str) {
    return ENTITY.matcher(str).replaceAll(match -> Matcher.quoteReplacement(String.valueOf(toChar(match.group(1)))));
  }

  public static String toEntity(int c) {
    return "&#" + c + ";";
  }

  public static char toChar(String number) {
    return (char) Integer.decode(number.substring(1)).intValue();
  }
}
