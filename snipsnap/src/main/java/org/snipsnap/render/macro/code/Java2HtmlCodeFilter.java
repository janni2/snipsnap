/*
 * This file is part of "SnipSnap Radeox Rendering Engine".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://radeox.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 * --LICENSE NOTICE--
 */

package org.snipsnap.render.macro.code;

import org.radeox.filter.context.FilterContext;
import org.radeox.macro.code.SourceCodeFormatter;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Colours Java source code for {code:njava}, in the colours of the Java2HTML library that was used before.
 */
public class Java2HtmlCodeFilter implements SourceCodeFormatter {
  private static final String CODE = "#000000";
  private static final String KEYWORD = "#0000c0";
  private static final String TYPE = "#c00000";
  private static final String LITERAL = "#990000";
  private static final String COMMENT = "#008000";
  private static final String JAVADOC_TAG = "#005500";

  private static final Set<String> TYPES = Set.of(
      "boolean", "byte", "char", "double", "float", "int", "long", "short", "void");
  private static final Set<String> KEYWORDS = Set.of(
      "abstract", "assert", "break", "case", "catch", "class", "const", "continue", "default", "do", "else", "enum",
      "extends", "false", "final", "finally", "for", "goto", "if", "implements", "import", "instanceof", "interface",
      "native", "new", "null", "package", "private", "protected", "public", "return", "static", "strictfp", "super",
      "switch", "synchronized", "this", "throw", "throws", "transient", "true", "try", "volatile", "while");

  private static final Pattern TOKEN = Pattern.compile(
      "(?<comment>/\\*(?s:.*?)(?:\\*/|\\z)|//.*)"
          + "|(?<literal>\"(?:\\\\.|[^\"\\\\\n])*+\"?|'(?:\\\\.|[^'\\\\\n])*+'?"
          + "|(?<![\\w.$])\\d(?:[eE][+-]|[\\w.])*+)"
          + "|(?<word>[\\w$]++)");
  private static final Pattern TAG = Pattern.compile("(?<![^\\s*])@\\w+");

  public int getPriority() {
    return 1;
  }

  public String getName() {
    return "njava";
  }

  public String filter(String content, FilterContext context) {
    Html html = new Html();
    String code = content.replace("\t", "  ");
    Matcher token = TOKEN.matcher(code);
    int end = 0;
    while (token.find()) {
      html.add(CODE, code.substring(end, token.start()));
      if (token.group("comment") != null) {
        addComment(html, token.group());
      } else if (token.group("literal") != null) {
        html.add(LITERAL, token.group());
      } else {
        html.add(KEYWORDS.contains(token.group()) ? KEYWORD : TYPES.contains(token.group()) ? TYPE : CODE, token.group());
      }
      end = token.end();
    }
    html.add(CODE, code.substring(end));
    return html.finish();
  }

  private static void addComment(Html html, String comment) {
    int end = 0;
    if (comment.startsWith("/**")) {
      Matcher tag = TAG.matcher(comment);
      while (tag.find()) {
        html.add(COMMENT, comment.substring(end, tag.start()));
        html.add(JAVADOC_TAG, tag.group());
        end = tag.end();
      }
    }
    html.add(COMMENT, comment.substring(end));
  }

  /** Text of the same colour goes into one element. */
  private static class Html {
    private final StringBuilder out = new StringBuilder();
    private String current;

    void add(String color, String text) {
      if (text.isEmpty()) {
        return;
      }
      if (!color.equals(current) && !text.isBlank()) {
        finish();
        out.append("<font color=\"").append(color).append("\">");
        current = color;
      }
      out.append(text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"));
    }

    String finish() {
      if (current != null) {
        out.append("</font>");
        current = null;
      }
      return out.toString();
    }
  }
}
