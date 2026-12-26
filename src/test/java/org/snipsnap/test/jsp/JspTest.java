package org.snipsnap.test.jsp;

import junit.framework.TestCase;
import org.apache.jasper.JspC;

import java.io.File;

/**
 * Pages are compiled when they are used first, this finds mistakes earlier.
 */
public class JspTest extends TestCase {
  public void testAllPagesCompile() throws Exception {
    JspC compiler = new JspC();
    compiler.setUriroot(new File("src/main/webapp").getAbsolutePath());
    compiler.setOutputDir(new File("target/jsp").getAbsolutePath());
    compiler.setClassPath(System.getProperty("java.class.path"));
    compiler.setCompile(true);
    compiler.setFailOnError(true);
    compiler.execute();
  }
}
