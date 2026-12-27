package org.snipsnap.render.code;

/** Colours the source code of a language in a block of code that begins with ``` and its name. */
public interface SourceCodeFormatter {
  String getName();

  /** Makes HTML of the code, everything in it has to be escaped. */
  String format(String code);
}
