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

package org.snipsnap.xmlrpc;

import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.snipsnap.util.SafeXml;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Vector;

/**
 * Translates between the XML of <a href="http://xmlrpc.com/spec.md">XML-RPC</a> and Java. A struct is
 * a Hashtable, an array a Vector.
 */
class XmlRpcCodec {
  private static final String DATE_FORMAT = "yyyyMMdd'T'HH:mm:ss";
  private static final int MAX_DEPTH = 100;

  record Call(String method, Vector<Object> params) {
  }

  static Call readCall(InputStream in) throws XmlRpcException {
    Element call = read(in, "methodCall");
    String method = call.elementTextTrim("methodName");
    if (method == null) {
      throw new XmlRpcException(0, "methodName is missing");
    }
    return new Call(method, readParams(call));
  }

  /** @return the result, null if there is none */
  static Object readResponse(InputStream in) throws XmlRpcException {
    Element response = read(in, "methodResponse");
    Element fault = response.element("fault");
    if (fault != null) {
      Object error = readValue(child(fault, "value"), 0);
      if (error instanceof Map<?, ?> struct && struct.get("faultCode") instanceof Integer code) {
        throw new XmlRpcException(code, String.valueOf(struct.get("faultString")));
      }
      throw new XmlRpcException(0, String.valueOf(error));
    }
    Vector<Object> params = readParams(response);
    return params.isEmpty() ? null : params.firstElement();
  }

  static byte[] writeCall(String method, List<?> params) throws XmlRpcException {
    StringBuilder out = new StringBuilder("<methodCall><methodName>");
    escape(out, method);
    out.append("</methodName><params>");
    for (Object param : params) {
      out.append("<param>");
      writeValue(out, param);
      out.append("</param>");
    }
    return document(out.append("</params></methodCall>"));
  }

  static byte[] writeResponse(Object result) throws XmlRpcException {
    StringBuilder out = new StringBuilder("<methodResponse><params><param>");
    writeValue(out, result);
    return document(out.append("</param></params></methodResponse>"));
  }

  static byte[] writeFault(int code, String message) {
    StringBuilder out = new StringBuilder("<methodResponse><fault><value><struct><member><name>faultString</name><value>");
    escape(out, message);
    out.append("</value></member><member><name>faultCode</name><value><int>").append(code);
    return document(out.append("</int></value></member></struct></value></fault></methodResponse>"));
  }

  private static Element read(InputStream in, String name) throws XmlRpcException {
    try {
      Element root = SafeXml.createReader().read(in).getRootElement();
      if (!name.equals(root.getName())) {
        throw new XmlRpcException(0, name + " expected");
      }
      return root;
    } catch (DocumentException e) {
      throw new XmlRpcException(0, "unable to read the XML: " + e.getMessage());
    }
  }

  private static Vector<Object> readParams(Element parent) throws XmlRpcException {
    Vector<Object> result = new Vector<>();
    Element params = parent.element("params");
    if (params != null) {
      for (Element param : params.elements("param")) {
        result.add(readValue(child(param, "value"), 0));
      }
    }
    return result;
  }

  private static Object readValue(Element value, int depth) throws XmlRpcException {
    if (depth > MAX_DEPTH) {
      throw new XmlRpcException(0, "too many levels");
    }
    if (value.elements().isEmpty()) {
      return value.getText();
    }
    Element type = value.elements().get(0);
    try {
      return switch (type.getName()) {
        case "string" -> type.getText();
        case "int", "i4" -> Integer.valueOf(type.getTextTrim());
        case "boolean" -> "1".equals(type.getTextTrim());
        case "double" -> Double.valueOf(type.getTextTrim());
        case "dateTime.iso8601" -> new SimpleDateFormat(DATE_FORMAT).parse(type.getTextTrim());
        case "base64" -> Base64.getMimeDecoder().decode(type.getText());
        case "struct" -> {
          Hashtable<String, Object> struct = new Hashtable<>();
          for (Element member : type.elements("member")) {
            struct.put(child(member, "name").getText(), readValue(child(member, "value"), depth + 1));
          }
          yield struct;
        }
        case "array" -> {
          Vector<Object> array = new Vector<>();
          for (Element element : child(type, "data").elements("value")) {
            array.add(readValue(element, depth + 1));
          }
          yield array;
        }
        default -> throw new XmlRpcException(0, "unknown type: " + type.getName());
      };
    } catch (IllegalArgumentException | ParseException e) {
      throw new XmlRpcException(0, "not a valid " + type.getName() + ": " + type.getText());
    }
  }

  private static Element child(Element parent, String name) throws XmlRpcException {
    Element child = parent.element(name);
    if (child == null) {
      throw new XmlRpcException(0, name + " is missing in " + parent.getName());
    }
    return child;
  }

  private static void writeValue(StringBuilder out, Object value) throws XmlRpcException {
    out.append("<value>");
    if (value instanceof String text) {
      escape(out, text);
    } else if (value instanceof Integer) {
      out.append("<int>").append(value).append("</int>");
    } else if (value instanceof Boolean flag) {
      out.append("<boolean>").append(flag ? 1 : 0).append("</boolean>");
    } else if (value instanceof Double) {
      out.append("<double>").append(value).append("</double>");
    } else if (value instanceof Date date) {
      out.append("<dateTime.iso8601>").append(new SimpleDateFormat(DATE_FORMAT).format(date)).append("</dateTime.iso8601>");
    } else if (value instanceof byte[] bytes) {
      out.append("<base64>").append(Base64.getEncoder().encodeToString(bytes)).append("</base64>");
    } else if (value instanceof Map<?, ?> struct) {
      out.append("<struct>");
      for (Map.Entry<?, ?> member : struct.entrySet()) {
        out.append("<member><name>");
        escape(out, String.valueOf(member.getKey()));
        out.append("</name>");
        writeValue(out, member.getValue());
        out.append("</member>");
      }
      out.append("</struct>");
    } else if (value instanceof List<?> array) {
      out.append("<array><data>");
      for (Object element : array) {
        writeValue(out, element);
      }
      out.append("</data></array>");
    } else {
      throw new XmlRpcException(0, value == null ? "null is not possible in XML-RPC"
          : "type is not possible in XML-RPC: " + value.getClass().getName());
    }
    out.append("</value>");
  }

  /** Characters outside of ASCII become entities, those that XML does not know are left out. */
  private static void escape(StringBuilder out, String text) {
    text.codePoints().forEach(c -> {
      if (c == '<' || c == '>' || c == '&' || c == '\r' || c > 126 && c < 0xD800 || c > 0xDFFF && c < 0xFFFE || c > 0xFFFF) {
        out.append("&#").append(c).append(';');
      } else if (c >= ' ' && c <= 126 || c == '\n' || c == '\t') {
        out.append((char) c);
      }
    });
  }

  private static byte[] document(StringBuilder content) {
    return ("<?xml version=\"1.0\"?>" + content).getBytes(StandardCharsets.US_ASCII);
  }
}
