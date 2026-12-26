package org.snipsnap.test.security;

import junit.framework.TestCase;
import org.dom4j.DocumentException;
import org.snipsnap.util.SafeFile;
import org.snipsnap.util.SafeXml;

import java.io.File;
import java.io.StringReader;

public class SafeInputTest extends TestCase {
  private final File base = new File("target", "safefile");

  public void testNamesInsideAreAccepted() {
    assertEquals(new File(base, "a/b c"), SafeFile.resolve(base, "a/b c"));
    assertEquals(new File(base, "a..b"), SafeFile.resolve(base, "a..b"));
  }

  public void testNamesOutsideAreRefused() {
    String[] names = {"../x", "a/../../x", "../safefile2/x", "a\0b"};
    for (String name : names) {
      try {
        SafeFile.resolve(base, name);
        fail("accepted: " + name);
      } catch (IllegalArgumentException expected) {
        // fine
      }
    }
  }

  public void testXmlWithDoctypeIsRefused() throws DocumentException {
    assertEquals("x", SafeXml.createReader().read(new StringReader("<a>x</a>")).getRootElement().getText());
    try {
      SafeXml.createReader().read(new StringReader(
        "<!DOCTYPE a [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><a>&e;</a>"));
      fail("accepted a document type");
    } catch (DocumentException expected) {
      // fine
    }
  }
}
