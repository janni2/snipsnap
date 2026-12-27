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
package org.snipsnap.snip.label;

import org.snipsnap.container.Service;
import org.snipsnap.util.ResourceManager;
import org.snipsnap.api.app.Application;
import org.snipsnap.net.ServletPluginLoader;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class TypeLabel extends BaseLabel {
  private static Map<String, String[]> types = null;

  /**
   * Get known types and their handlers (potentially no handlers)
   * The syntaxt of the file is "<type> <viewhandler>:<edithandler>"
   *
   * @return a map of the structure type:{viewhandler,edithandler}
   */
  private static Map<String, String[]> getTypeMap() {
    if (types == null) {
      types = new HashMap<>();
      Iterator<String> iter = Service.providerNames(TypeLabel.class).iterator();

      while (iter.hasNext()) {
        String typeInfo = iter.next().trim();
        if (!"".equals(typeInfo) && !typeInfo.startsWith("#")) {
          String[] entry = typeInfo.split("\\p{Space}+|:");
          String[] handlers = new String[2];
          switch (entry.length) {
            case 3:
              handlers[1] = entry[2];
            case 2:
              handlers[0] = entry[1];
            case 1:
              types.put(entry[0], handlers);
              break;
          }
        }
      }
    }
    return types;
  }

  /**
   * Get known types.
   *
   * @return a set of type names
   */
  public static Set<String> getTypes() {
    return getTypeMap().keySet();
  }

  /**
   * Get a view handler for the provided type name.
   *
   * @param type the type name
   * @return a view handler or null
   */
  public static String getViewHandler(String type) {
    String[] handlers = getTypeMap().get(type);
    if (null != handlers) {
      return handlers[0];
    }
    return null;
  }

  /**
   * Get an edit handler for the provided type name.
   *
   * @param type the type name
   * @return an edit handler or null
   */
  public static String getEditHandler(String type) {
    String[] handlers = getTypeMap().get(type);
    if (null != handlers) {
      return handlers[1];
    }
    return null;
  }

  private String type;
  private String viewHandler;
  private String editHandler;

  public TypeLabel() {
    name = "Type";
    setValue(value);
  }

  public TypeLabel(String value) {
    this();
    setValue(value);
  }

  public String getType() {
    return "TypeLabel";
  }

  public void setValue(String value) {
    if (null != value && !"".equals(value)) {
      String values[] = value.split(",");
      type = (values.length > 0 ? values[0] : "");
      viewHandler = (values.length > 1 ? values[1] : "");
      editHandler = (values.length > 2 ? values[2] : "");
    }
    super.setValue(value);
  }

  public String getValue() {
    return
            (isNull(type) ? "" : type) +
            (isNull(viewHandler) ? (isNull(editHandler) ? "" : ",") : "," + viewHandler) +
            (isNull(editHandler) ? "" : "," + editHandler);
  }

  private boolean isNull(String var) {
    return var == null || "".equals(var);
  }

  public String getTypeValue() {
    return type;
  }

  public String getViewHandler() {
    return "".equals(viewHandler) ? null : viewHandler;
  }

  public String getEditHandler() {
    return "".equals(editHandler) ? null : editHandler;
  }

  public String getInputProxy() {
    if (!Application.get().getUser().isAdmin()) {
      return message("label.type.adminonly");
    }
    Set<String> plugins = ServletPluginLoader.getPlugins().keySet();
    String nothing = "<option value=\"\">" + message("label.type.nohandler") + "</option>";
    return "<input type=\"hidden\" name=\"label.name\" value=\"" + html(name) + "\"/>"
      + "<table border=\"0\" cellpadding=\"0\" cellspacing=\"2\">"
      + row("label.type.type", "label.type", "", getTypes(), type)
      + row("label.type.view", "label.viewhandler", nothing, plugins, getViewHandler())
      + row("label.type.edit", "label.edithandler", nothing, plugins, getEditHandler())
      + "</table>";
  }

  private String row(String title, String parameter, String firstOption, Set<String> options, String selected) {
    StringBuilder row = new StringBuilder("<tr><td>").append(message(title)).append("</td><td>");
    row.append("<select name=\"").append(parameter).append("\" size=\"1\">").append(firstOption);
    for (String option : options) {
      row.append(option.equals(selected) ? "<option selected=\"selected\">" : "<option>").append(html(option)).append("</option>");
    }
    return row.append("</select></td></tr>").toString();
  }

  private static String message(String key) {
    return ResourceManager.getString("i18n.messages", key);
  }

  public String getListProxy() {
    StringBuilder buffer = new StringBuilder();
    buffer.append("<td>");
    buffer.append(html(name));
    buffer.append("</td><td>");
    buffer.append(html(type));
    buffer.append("</td>");
    return buffer.toString();
  }

  public void handleInput(Map<String, String> input) {
    // ADMIN ONLY!
    if (Application.get().getUser().isAdmin()) {
      super.handleInput(input);
      if (input.containsKey("label.type")) {
        type = input.get("label.type");
      }
      if (input.containsKey("label.viewhandler")) {
        viewHandler = input.get("label.viewhandler");
      }
      if (input.containsKey("label.edithandler")) {
        editHandler = input.get("label.edithandler");
      }
      // tricky ... set the actual value by using our own getValue() method
      super.setValue(getValue());
    }
  }
}
