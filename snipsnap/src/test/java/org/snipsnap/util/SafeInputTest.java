package org.snipsnap.util;

import org.junit.jupiter.api.Test;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;
import org.snipsnap.api.app.Application;
import org.snipsnap.render.PageParameters;
import org.snipsnap.snip.storage.SnipDataSerializer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringReader;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

public class SafeInputTest {
  private final File base = new File("target", "safefile");

  @Test
  public void testNamesInsideAreAccepted() {
    assertEquals(new File(base, "a/b c"), SafeFile.resolve(base, "a/b c"));
    assertEquals(new File(base, "a..b"), SafeFile.resolve(base, "a..b"));
  }

  @Test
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

  @Test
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

  @Test
  public void testEveryPageCanBeReadAgain() throws Exception {
    assertEquals("a ]]> b ]]>]]> \u00e4 \ud83d\ude00 <c> &amp;\n\tx", writeAndRead("a ]]> b ]]>]]> \u00e4 \ud83d\ude00 <c> &amp;\n\tx"));
    assertEquals("a b c", writeAndRead("a\u0001b\uffffc"), "characters that XML does not allow");
  }

  private static String writeAndRead(String content) throws Exception {
    Element snip = new SnipDataSerializer().serialize(Map.of("name", "Page", "content", content));
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    XMLWriter writer = SafeXml.createWriter(out, new OutputFormat());
    writer.write(DocumentHelper.createDocument(snip));
    writer.flush();
    return SafeXml.createReader().read(new ByteArrayInputStream(out.toByteArray())).getRootElement().elementText("content");
  }

  @Test
  public void testPageParametersContainNoMarkup() {
    String text = "<b>{link:a|b} $c \\ [d] \"ä & #";
    Map<String, Object> old = Application.get().getParameters();
    Application.get().setParameters(Map.of("text", text));
    String escaped = (String) PageParameters.get().get("text");
    Application.get().setParameters(old);
    assertFalse(Pattern.compile("[<>{}|\\\\$\\[\\]\"]").matcher(escaped).find(), escaped);
    assertEquals(text, PageParameters.unescape(escaped));
  }
}
