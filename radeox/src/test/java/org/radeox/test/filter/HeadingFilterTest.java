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
import org.radeox.filter.HeadingFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class HeadingFilterTest extends FilterTestSupport {

  @BeforeEach
  protected void setUp() throws Exception {
    filter = new HeadingFilter();
    super.setUp();
  }

  @Test
  public void testHeading() {
    assertEquals("<h3 class=\"heading-1\">Test</h3>", filter.filter("1 Test", context));
  }

  @Test
  public void testSubHeadings() {
    assertEquals("<h3 class=\"heading-1\">Test</h3>\n" +
        "<h3 class=\"heading-1-1\">Test</h3>\n" +
        "<h3 class=\"heading-1-1-1\">Test</h3>\n" +
        "<h3 class=\"heading-1\">Test</h3>", filter.filter("1 Test\n1.1 Test\n1.1.1 Test\n1 Test", context));
  }
}
