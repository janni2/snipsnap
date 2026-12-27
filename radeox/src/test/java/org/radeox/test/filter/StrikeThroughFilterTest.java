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
import org.radeox.filter.StrikeThroughFilter;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class StrikeThroughFilterTest extends FilterTestSupport {

  @BeforeEach
  protected void setUp() throws Exception {
    filter = new StrikeThroughFilter();
    super.setUp();
  }

  @Test
  public void testStrikeThroughDash() {
    assertEquals("Test<strike class=\"strike\">Test-Text</strike>", filter.filter("Test--Test-Text--", context));
  }

  @Test
  public void testStrikeThroughDoubleDash() {
    assertEquals("Test<strike class=\"strike\">Test</strike>Text--", filter.filter("Test--Test--Text--", context));
  }

  @Test
  public void testStartStrikeThrough() {
    assertEquals("Test<strike class=\"strike\">Text</strike>", filter.filter("Test--Text--", context));
  }

  @Test
  public void testEndStrikeThrough() {
    assertEquals("<strike class=\"strike\">Text</strike>Test", filter.filter("--Text--Test", context));
  }

  @Test
  public void testStrikeThrough() {
    assertEquals("Test<strike class=\"strike\">Text</strike>Test", filter.filter("Test--Text--Test", context));
  }

  @Test
  public void testSeveralWords() {
    assertEquals("<strike class=\"strike\">a</strike> <strike class=\"strike\">b</strike>", filter.filter("--a-- --b--", context));
  }

  /** The time doubled with every letter. */
  @Test
  public void testLongTextWithoutEnd() {
    String text = "--" + "a".repeat(200) + "----";
    assertTimeoutPreemptively(Duration.ofSeconds(5), () -> assertEquals(text, filter.filter(text, context)));
  }

  @Test
  public void testFourDashes() {
    assertEquals("----", filter.filter("----",context));
  }

  @Test
  public void testFiveDashes() {
    assertEquals("-----", filter.filter("-----", context));
  }

  @Test
  public void testHtmlComment() {
    assertEquals("<!-- comment -->", filter.filter("<!-- comment -->", context));
  }

}
