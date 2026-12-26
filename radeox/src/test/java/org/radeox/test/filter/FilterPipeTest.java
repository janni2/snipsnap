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
import org.radeox.filter.BoldFilter;
import org.radeox.filter.Filter;
import org.radeox.filter.FilterPipe;
import org.radeox.filter.KeyFilter;
import org.radeox.filter.LineFilter;
import org.radeox.filter.context.FilterContext;
import org.radeox.test.filter.mock.MockReplacedFilter;
import org.radeox.test.filter.mock.MockReplacesFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FilterPipeTest extends FilterTestSupport {
  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
  }

  @Test
  public void testBefore() {
    FilterPipe fp = new FilterPipe();

    Filter f1 = new Filter() {
      public String[] before() {
        return FilterPipe.EMPTY_BEFORE;
      }

      public void setInitialContext(InitialRenderContext context) {
      }

      public String[] replaces() {
        return new String[0];
      }

      public String filter(String input, FilterContext context) {
        return null;
      }
    };
    // f2 should be inserted before f1
    Filter f2 = new Filter() {
      public String[] before() {
        return FilterPipe.FIRST_BEFORE;
      }

      public String[] replaces() {
        return new String[0];
      }

      public void setInitialContext(InitialRenderContext context) {
      }

      public String filter(String input, FilterContext context) {
        return null;
      }
    };
    fp.addFilter(f1);
    fp.addFilter(f2);
    assertEquals(fp.getFilter(0), f2, "'FIRST_BEFORE Filter is first in FilterPipe");
  }

  @Test
  public void testReplace() {
    FilterPipe fp = new FilterPipe();

    Filter f1 = new MockReplacedFilter();
    Filter f2 = new MockReplacesFilter();

    fp.addFilter(f1);
    fp.addFilter(f2);

    fp.init();

    assertTrue(-1 == fp.index("org.radeox.test.filter.mock.MockReplacedFilter"), "MockReplacedFilter is removed from FilterPipe");
    assertTrue(-1 != fp.index("org.radeox.test.filter.mock.MockReplacesFilter"), "MockReplacesFilter is not removed from FilterPipe");
  }

  @Test
  public void testBeforeNamedFilter() {
    FilterPipe fp = new FilterPipe();
    Filter bold = new BoldFilter();
    Filter line = new LineFilter();
    Filter beforeLine = new KeyFilter() {
      public String[] before() {
        return new String[]{LineFilter.class.getName(), "not.in.the.Pipe"};
      }
    };

    fp.addFilter(bold);
    fp.addFilter(line);
    fp.addFilter(beforeLine);

    assertSame(bold, fp.getFilter(0));
    assertSame(beforeLine, fp.getFilter(1));
    assertSame(line, fp.getFilter(2));
  }
}
