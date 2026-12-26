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
import org.radeox.api.engine.context.RenderContext;
import org.radeox.filter.LinkTestFilter;
import org.radeox.test.filter.mock.MockWikiRenderEngine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LinkTestFilterTest extends FilterTestSupport {

  @BeforeEach
  protected void setUp() throws Exception {
    filter = new LinkTestFilter();
    context.getRenderContext().setRenderEngine(new MockWikiRenderEngine());
    super.setUp();
  }

  @Test
  public void testUrlInLink() {
    assertEquals("<div class=\"error\">Do not surround URLs with [...].</div>", filter.filter("[http://radeox.org]",context), "Url is reported");
  }
  @Test
  public void testCreate() {
    assertEquals("'Roller' - 'Roller'", filter.filter("[Roller]", context));
  }

  @Test
  public void testLink() {
    assertEquals("link:SnipSnap|SnipSnap", filter.filter("[SnipSnap]", context));
  }

  @Test
  public void testLinkLower() {
    assertEquals("link:stephan|stephan", filter.filter("[stephan]", context));
  }

  @Test
  public void testLinkAlias() {
    assertEquals("link:stephan|alias", filter.filter("[alias|stephan]", context));
  }

  @Test
  public void testLinkAliasAnchor() {
    assertEquals("link:stephan|alias#hash", filter.filter("[alias|stephan#hash]", context));
  }

  @Test
  public void testLinkAliasAnchorType() {
    assertEquals("link:stephan|alias#hash", filter.filter("[alias|type:stephan#hash]", context));
  }

  @Test
  public void testLinkCacheable() {
    RenderContext renderContext = context.getRenderContext();
    renderContext.setCacheable(false);
    filter.filter("[SnipSnap]", context);
    renderContext.commitCache();
    assertTrue(renderContext.isCacheable(), "Normal link is cacheable");
  }

  @Test
  public void testCreateLinkNotCacheable() {
    RenderContext renderContext = context.getRenderContext();
    renderContext.setCacheable(false);
    filter.filter("[Roller]", context);
    renderContext.commitCache();
    assertTrue(! renderContext.isCacheable(), "Non existing link is not cacheable");
  }

  @Test
  public void testLinksWithEscapedChars() {
    assertEquals("'<link>' - '&#60;link&#62;'", filter.filter("[<link>]", context));
  }
}
