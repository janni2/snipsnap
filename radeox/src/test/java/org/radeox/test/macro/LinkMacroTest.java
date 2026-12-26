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

package org.radeox.test.macro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LinkMacroTest extends MacroTestSupport {

//  public void testFile() {
//    String result = EngineManager.getInstance().render("{link:Test|c:\\some\\file}", context);
//    assertEquals("<a href=\"\"></a>", result);
//  }

  @Test
  public void testSimpleLink() {
    String result = engine.render("{link:TEST|http://foo.com/}", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">TEST</a></span>", result);
  }

  @Test
  public void testSimpleLinkWithoutName() {
    String result = engine.render("{link:http://foo.com/}", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">&#104;ttp://foo.com/</a></span>", result);
  }

  @Test
  public void testCorrectEndWithSpace() {
    String result = engine.render("{link:TEST|http://foo.com/} ", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">TEST</a></span> ", result);
  }

  @Test
  public void testCorrectEndWithComma() {
    String result = engine.render("{link:TEST|http://foo.com/},", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">TEST</a></span>,", result);
  }

  @Test
  public void testCorrectEndWithSpaceAndComma() {
    String result = engine.render("{link:TEST|http://foo.com/} ,", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">TEST</a></span> ,", result);
  }

  @Test
  public void testSimpleLinkWithoutNameAndComma() {
    String result = engine.render("{link:http://foo.com/},", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/\">&#104;ttp://foo.com/</a></span>,", result);
  }

  @Test
  public void testLinkWithAmpersand() {
    String result = engine.render("{link:test|http://foo.com/foo.cgi?test=aaa&test1=bbb},", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/foo.cgi?test=aaa&test1=bbb\">test</a></span>,", result);
  }

  @Test
  public void testAddressCannotAddAttributes() {
    String result = engine.render("{link:x|http://foo.com/\"onclick=\"alert(1)}", context);
    assertEquals("<span class=\"nobr\"><a href=\"http://foo.com/&#34;onclick=&#34;alert(1)\">x</a></span>", result);
  }

  @Test
  public void testScriptsAreNoAddress() {
    String[] scripts = {"javascript:alert(1)", " JavaScript:alert(1)", "javascript&#58;alert(1)",
      "javascript&colon;alert(1)", "java&Tab;script:alert(1)", "data:text/html,x", "vbscript:x"};
    for (String script : scripts) {
      assertFalse(engine.render("{link:x|" + script + "}", context).contains("<a "), script);
      assertFalse(engine.render("{quote:" + script + "}y{quote}", context).contains("<a "), script);
    }
  }

  @Test
  public void testAllowedAddresses() {
    String[] addresses = {"https://foo.com/a?b=c&d=e#f", "mailto:me@foo.com", "file://server/share", "space/start",
      "/start", "?a=b:c", "#top", "HTTP://foo.com"};
    for (String address : addresses) {
      assertTrue(engine.render("{link:x|" + address + "}", context).contains("<a href=\"" + address + "\">x</a>"), address);
    }
  }
}
