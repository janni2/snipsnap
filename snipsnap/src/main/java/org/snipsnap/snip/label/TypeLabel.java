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

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class TypeLabel extends BaseLabel {
  private static final Set<String> TYPES = readTypes();

  public TypeLabel() {
    name = "Type";
  }

  public TypeLabel(String value) {
    this();
    setValue(value);
  }

  private static Set<String> readTypes() {
    Set<String> types = new LinkedHashSet<>();
    Service.providerNames(TypeLabel.class).forEach(line -> {
      if (!line.isBlank() && !line.startsWith("#")) {
        types.add(line.trim());
      }
    });
    return types;
  }

  public String getType() {
    return "TypeLabel";
  }

  public String getInputProxy() {
    if (!Application.get().getUser().isAdmin()) {
      return message("label.type.adminonly");
    }
    StringBuilder form = new StringBuilder("<input type=\"hidden\" name=\"label.name\" value=\"").append(html(name)).append("\"/>");
    form.append(message("label.type.type")).append(" <select name=\"label.value\" size=\"1\">");
    for (String type : TYPES) {
      form.append(type.equals(value) ? "<option selected=\"selected\">" : "<option>").append(html(type)).append("</option>");
    }
    return form.append("</select>").toString();
  }

  private static String message(String key) {
    return ResourceManager.getString("i18n.messages", key);
  }

  public void handleInput(Map<String, String> input) {
    if (Application.get().getUser().isAdmin()) {
      super.handleInput(input);
    }
  }
}
