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

package org.radeox.test.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.engine.context.BaseInitialRenderContext;
import org.radeox.filter.context.BaseFilterContext;
import org.radeox.filter.context.FilterContext;
import org.radeox.filter.regex.RegexReplaceFilter;
import org.radeox.filter.regex.RegexTokenFilter;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.radeox.filter.HeadingFilter;
import org.radeox.filter.Filter;
import org.radeox.macro.code.XmlCodeFilter;

import java.text.MessageFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BasicRegexTest {
  private static String BOLD_TEST_REGEX = "(^|>|[[:space:]]+)__(.*?)__([[:space:]]+|<|$)";

  @BeforeEach
  protected void setUp() throws Exception {
  }

  // filter.heading.match=^[[:space:]]*(1(\\.1)*)[[:space:]]+(.*?)$
  //filter.heading.print=<h3 class=\"heading-{0}\">{1}</h3>

  @Test
  public void testStartEnd() {
    Pattern p = Pattern.compile("^A.*B$", Pattern.MULTILINE);
    Matcher m = p.matcher("A1234567B");
    assertTrue(m.matches(), "^...$ pattern found");
  }

  @Test
  public void testHeading() {
    FilterContext context = new BaseFilterContext();
    context.setRenderContext(new BaseRenderContext());
    Filter filter = new HeadingFilter();
    filter.setInitialContext(new BaseInitialRenderContext());
    assertEquals("<h3 class=\"heading-1\">test</h3>", filter.filter("1 test", context), "Heading replaced");
  }

  @Test
  public void testByHandHeading() {
    RegexTokenFilter filter = new RegexTokenFilter() {
      public void handleMatch(StringBuffer buffer, MatchResult result, FilterContext context) {
        String outputTemplate = "<h3 class=\"heading-{0}\">{1}</h3>";
        MessageFormat formatter = new MessageFormat("");
        formatter.applyPattern(outputTemplate);
        buffer.append(formatter.format(new Object[]{result.group(1).replace('.', '-'), result.group(3)}));
      }
    };
    filter.addRegex("^[\\p{Space}]*(1(\\.1)*)[\\p{Space}]+(.*?)$", "");
    FilterContext context = new BaseFilterContext();
    context.setRenderContext(new BaseRenderContext());
    assertEquals("<h3 class=\"heading-1\">testHand</h3>", filter.filter("1 testHand", context), "Heading replaced");
  }

  @Test
  public void testWordBorders() {
    Pattern p = Pattern.compile("\\bxsl\\b", Pattern.MULTILINE);
    Matcher m = p.matcher("test xsl test");
    assertTrue(m.find(), "Word found");
    m = p.matcher("testxsltest");
    assertTrue(!m.find(), "Word not found");
  }

  @Test
  public void testByHandUrl() {
    //([^\"'=]|^)
//    Pattern p = Pattern.compile("((http|ftp)s?://(%[[:digit:]A-Fa-f][[:digit:]A-Fa-f]|[-_.!~*';/?:@#&=+$,[:alnum:]])+)", Pattern.MULTILINE);
    Pattern p = Pattern.compile("(http|ftp)s?://([-_.!~*';/?:@#&=+$,\\p{Alnum}])+", Pattern.MULTILINE);
    Matcher m = p.matcher("http://snipsnap.org");
    assertTrue(m.matches(), "A Url found");
  }

  @Test
  public void testXmlCodeFilter() {
    Pattern p = Pattern.compile("\"(([^\"\\\\]|\\.)*)\"", Pattern.MULTILINE);
    Matcher m = p.matcher("<xml attr=\"attr\"/>");

    assertEquals("<xml attr=<span class=\"xml-quote\">\"attr\"</span>/>", m.replaceAll("<span class=\"xml-quote\">\"$1\"</span>"), "Quote replaced");

    XmlCodeFilter xmlCodeFilter = new XmlCodeFilter();
    FilterContext context = new BaseFilterContext();
    context.setRenderContext(new BaseRenderContext());
    assertEquals("<xml a=<span class=\"xml-quote\">\"attr\"</span>><node>text</node></xml>", xmlCodeFilter.filter("<xml a=\"attr\"><node>text</node></xml>", context), "XmlCodeFilter works");
  }

  @Test
  public void testBackreference() {
    Pattern p = Pattern.compile("\\{([^:}]+)(?::([^\\}]*))?\\}(.*?)\\{\\1\\}", Pattern.MULTILINE);
    Matcher matcher = p.matcher("{code:xml}<xml a=\"attr\"><node>text</node></xml>{code}");
    assertTrue(matcher.find(), "A Backreference Regex found");
    assertNotNull(matcher.group(3), "Content not null");
    assertEquals("<xml a=\"attr\"><node>text</node></xml>", matcher.group(3), "Content found");
  }

  @Test
  public void testRegexBasic() {
    Pattern p = Pattern.compile("A", Pattern.MULTILINE);
    Matcher m = p.matcher("AB");

    assertTrue(m.find(), "A Regex found");
 }

  @Test
  public void testMultiline() {
    Pattern p = Pattern.compile("A.*B", Pattern.DOTALL);
    Matcher m = p.matcher("A123\n456B");

    assertTrue(m.matches(), "Multiline Regex found");
  }

  @Test
  public void testByHandBold() {
    Pattern p = Pattern.compile(BOLD_TEST_REGEX, Pattern.MULTILINE);
    Matcher m = p.matcher("__test__");

    assertEquals("<b>test</b>", m.replaceAll("$1<b>$2</b>$3"), "Bold replaced by hand");
  }

  @Test
  public void testRegexFilterBold() {
    RegexReplaceFilter filter = new RegexReplaceFilter();
    filter.addRegex(BOLD_TEST_REGEX, "$1<b>$2</b>$3");
    FilterContext context = new BaseFilterContext();
    context.setRenderContext(new BaseRenderContext());
    assertEquals("<b>test</b>", filter.filter("__test__", context), "Bold replaced with RegexFilter");

  }
}
