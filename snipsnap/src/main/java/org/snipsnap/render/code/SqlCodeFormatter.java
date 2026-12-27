package org.snipsnap.render.code;

public class SqlCodeFormatter extends RegexCodeFormatter {
  public SqlCodeFormatter() {
    super("sql");
    add("\\bVARCHAR\\b", "object");
    add("\\b(SELECT|DELETE|UPDATE|WHERE|FROM|GROUP|BY|HAVING)\\b", "keyword");
  }
}
