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
import org.radeox.filter.BoldFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BoldFilterTest extends FilterTestSupport {

   @BeforeEach
   protected void setUp() throws Exception {
    filter = new BoldFilter();
    super.setUp();
  }

  @Test
  public void testBold() {
    assertEquals("<b class=\"bold\">Text</b>", filter.filter("__Text__", context));
  }

  @Test
  public void testBoldMustStartAndEndWithSpace() {
    assertEquals("Test__Text__Test", filter.filter("Test__Text__Test", context));
  }

  @Test
  public void testSeveralBoldWords() {
    assertEquals("<b class=\"bold\">a</b> <b class=\"bold\">b</b>", filter.filter("__a__ __b__", context));
    assertEquals("<b class=\"bold\">a</b>\n<b class=\"bold\">b</b>", filter.filter("__a__\n__b__", context));
  }

  @Test
  public void testBoldWithPunctuation() {
    assertEquals("<b class=\"bold\">Text</b>:", filter.filter("__Text__:", context));
  }
}
