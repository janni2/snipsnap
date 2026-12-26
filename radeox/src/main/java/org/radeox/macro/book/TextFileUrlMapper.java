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


package org.radeox.macro.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.radeox.util.Encoder;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages links to keys, mapping is read from a text file
 *
 * @author Stephan J. Schmidt
 * @version $Id: TextFileUrlMapper.java,v 1.6 2003/06/11 10:04:27 stephan Exp $
 */

public abstract class TextFileUrlMapper implements UrlMapper {
  private static final Logger LOG = LoggerFactory.getLogger(TextFileUrlMapper.class);

  private final Map<String, String> services = new HashMap<>();

  public abstract String getFileName();

  public abstract String getKeyName();

  public TextFileUrlMapper(Class<?> klass) {

    boolean fileNotFound = false;
    try {
      BufferedReader br = new BufferedReader(
          new InputStreamReader(
              new FileInputStream(getFileName())));
      addMapping(br);
    } catch (IOException e) {
      LOG.warn("Unable to read {}", getFileName());
      fileNotFound = true;
    }

    if (fileNotFound) {
      BufferedReader br = null;
      try {
        br = new BufferedReader(
            new InputStreamReader(
                klass.getResourceAsStream("/"+getFileName())));
        addMapping(br);
      } catch (Exception e) {
        LOG.warn("Unable to read /{} from jar", getFileName());
      }
    }
  }

  public void addMapping(BufferedReader reader) throws IOException {
    String line;
    while ((line = reader.readLine()) != null) {
      if (!line.startsWith("#")) {
        int index = line.indexOf(" ");
        services.put(line.substring(0, index), Encoder.escape(line.substring(index + 1)));
      }
    }
  }

  public Writer appendTo(Writer writer) throws IOException {
    writer.write("{table}\n");
    writer.write("Service|Url\n");
    for (Map.Entry<String, String> entry : services.entrySet()) {
      writer.write(entry.getKey());
      writer.write("|");
      writer.write(entry.getValue());
      writer.write("\n");
    }
    writer.write("{table}");
    return writer;
  }

  public boolean contains(String external) {
    return services.containsKey(external);
  }

  public Writer appendUrl(Writer writer, String key) throws IOException {
    if (services.size() == 0) {
      writer.write(getKeyName());
      writer.write(":");
      writer.write(key);
    } else {
      writer.write("(");
      String separator = "";
      for (Map.Entry<String, String> entry : services.entrySet()) {
        writer.write(separator);
        writer.write("<a href=\"");
        writer.write(entry.getValue());
        writer.write(Encoder.escapeAttribute(key));
        writer.write("\">");
        writer.write(entry.getKey());
        writer.write("</a>");
        separator = " &#x7c; ";
      }
      writer.write(")");
    }
    return writer;
  }
}
