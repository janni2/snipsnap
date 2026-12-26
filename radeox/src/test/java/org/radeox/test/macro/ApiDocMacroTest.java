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

import junit.framework.Test;
import junit.framework.TestSuite;

public class ApiDocMacroTest extends MacroTestSupport {
  public ApiDocMacroTest(String name) {
    super(name);
  }

  public static Test suite() {
    return new TestSuite(ApiDocMacroTest.class);
  }

  public void testApi() {
    String result = engine.render("{api-docs}", context);
    // the order of the rows depends on the version of Java
    assertTrue(result, result.contains("<tr><th>Binding</th><th>BaseUrl</th><th>Converter Name</th></tr>"));
    assertTrue(result, result.contains("<td>java131</td><td><span class=\"nobr\">" +
        "<a href=\"http://java.sun.com/j2se/1.3.1/docs/api/\">&#104;ttp://java.sun.com/j2se/1.3.1/docs/api/</a>" +
        "</span></td><td>Java</td></tr>"));
    assertTrue(result, result.contains("<td>ruby</td><td><span class=\"nobr\">" +
        "<a href=\"http://www.rubycentral.com/book/ref_c_\">&#104;ttp://www.rubycentral.com/book/ref_c_</a>" +
        "</span></td><td>Ruby</td></tr>"));
    assertEquals(9, result.split("<tr").length);
  }


}
