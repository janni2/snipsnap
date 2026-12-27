/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
package org.snipsnap.util;

import org.dom4j.io.OutputFormat;
import org.dom4j.io.SAXReader;
import org.dom4j.io.XMLWriter;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import java.io.BufferedWriter;
import java.io.FilterWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/** Creates XML readers that refuse external entities, and writers whose output can be read again. */
public class SafeXml {
  /** Refuses document types and thereby external entities. */
  public static SAXReader createReader() {
    try {
      SAXParserFactory factory = SAXParserFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      XMLReader reader = factory.newSAXParser().getXMLReader();
      return new SAXReader(reader);
    } catch (ParserConfigurationException | SAXException e) {
      throw new IllegalStateException("unable to create a safe XML parser", e);
    }
  }

  /** Writes UTF-8, with a space for every character that XML does not allow. */
  public static XMLWriter createWriter(OutputStream out, OutputFormat format) {
    Writer writer = new FilterWriter(new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8))) {
      @Override
      public void write(int c) throws IOException {
        out.write(legal((char) c));
      }

      @Override
      public void write(char[] text, int start, int length) throws IOException {
        for (int i = start; i < start + length; i++) {
          write(text[i]);
        }
      }

      @Override
      public void write(String text, int start, int length) throws IOException {
        for (int i = start; i < start + length; i++) {
          write(text.charAt(i));
        }
      }
    };
    return new XMLWriter(writer, format);
  }

  /** The character itself or a space if XML does not allow it. */
  public static char legal(char c) {
    boolean illegal = c < 0x20 && c != '\t' && c != '\n' && c != '\r' || c == 0xFFFE || c == 0xFFFF;
    return illegal ? ' ' : c;
  }
}
