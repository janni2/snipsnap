package org.radeox.macro.code;

public class XmlCodeFormatter extends RegexCodeFormatter {
  public XmlCodeFormatter() {
    super("xml");
    add("&#60;/?.*?&#62;", "tag");
    add("\\bxsl:[^&\\s]*\\b", "keyword");
  }
}
