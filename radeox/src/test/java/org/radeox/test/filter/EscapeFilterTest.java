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
import org.radeox.api.engine.context.InitialRenderContext;
import org.radeox.filter.EscapeFilter;
import org.radeox.filter.Filter;
import org.radeox.filter.FilterPipe;
import org.radeox.filter.context.FilterContext;
import org.radeox.util.Encoder;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class EscapeFilterTest extends FilterTestSupport {
  @BeforeEach
  protected void setUp() throws Exception {
    filter = new EscapeFilter();
    super.setUp();
  }

  @Test
  public void testEscapeH() {
    assertEquals("&#104;", filter.filter("\\h", context), "h is escaped");
  }

  @Test
  public void testBackslash() {
    // test "\\"
    assertEquals("\\\\", filter.filter("\\\\", context), "\\\\ is kept escaped");
  }

  @Test
  public void testBeforeEscape() {
    FilterPipe fp = new FilterPipe();
    Filter f = new Filter() {
      public String[] replaces() {
        return new String[0];
      }

      public void setInitialContext(InitialRenderContext context) {
      }

      public String[] before() {
        return FilterPipe.EMPTY_BEFORE;
      }

      public String filter(String input, FilterContext context) {
        return null;
      }

      public String getDescription() {
        return "";
      }
    };

    fp.addFilter(f);
    fp.addFilter(filter);
    assertEquals(fp.getFilter(0), filter, "EscapeFilter is first");
  }

  @Test
  public void testHTMLEncoderEscape() {
    assertEquals("&#60;link&#62;", Encoder.escape("<link>"));
  }

  @Test
  public void testHTMLEncoderUnescape() {
    assertEquals("<link>", Encoder.unescape("&#60;link&#62;"));
  }

  /** SnipSnap allows entities such as &amp;auml; in the text. */
  @Test
  public void testAmpersandIsKept() {
    assertEquals("&", filter.filter("&", context));
  }

}
