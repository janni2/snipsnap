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

package org.snipsnap.api.label;

import org.snipsnap.util.StringUtil;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.container.Components;
import org.snipsnap.snip.label.LabelManager;

import java.util.*;

/**
 * Stores Label information for a snip
 *
 * @author stephan
 * @version $Id: Labels.java 1609 2004-05-18 13:28:38Z stephan $
 */

public class Labels {
  private Map<String, Map<String, Label>> labels;
  private String cache;

  public Labels() {
    this.labels = new HashMap<>();
  }

  public Labels(Snip snip, String labelString) {
    cache = labelString;
    deserialize(snip, labelString);
  }

  public void addLabel(Label label) {
    // TODO: check if label with same name exists
    // additional parameter 'overwrite' or exception or return value?
    // (decision should to be made by user)
    cache = null;
    Map<String, Label> map = this.labels.get(label.getName());
    if (map == null) {
      map = new HashMap<>();
      this.labels.put(label.getName(), map);
    }
    map.put(label.getValue(), label);
  }

  public void addLabel(String name, String value) {
    // TODO: check if label with same name exists
    // additional parameter 'overwrite' or exception or return value?
    // (decision should to be made by user)
    cache = null;
    org.snipsnap.api.label.Label label = createDefaultLabel(name, value);
    addLabel(label);
  }

  public Label getLabel(String name) {
    Map<String, Label> map = this.labels.get(name);
    if (map == null) return null;
    Iterator<org.snipsnap.api.label.Label> it = map.values().iterator();
    return it.hasNext() ? it.next() : null;
  }

  public org.snipsnap.api.label.Label getLabel(String name, String value) {
    Map<String, Label> map = this.labels.get(name);
    if (map == null) return null;
    return map.get(value);
  }

  public Collection<Label> getAll() {
    Collection<Label> result = new ArrayList<>();

    for (Map<String, Label> map : labels.values()) {
      result.addAll(map.values());
    }
    return result;
  }

  public Collection<Label> getLabels(String type) {
    ArrayList<Label> result = new ArrayList<>();
    if (null == type) {
      return result;
    }

    for (Map<String, Label> map : labels.values()) {
      for (org.snipsnap.api.label.Label label : map.values()) {
        if (null != label && type.equals(label.getType())) {
          result.add(label);
        }
      }
    }
    return result;
  }

  public void removeLabel(String name, String value) {
    cache = null;
    Map<String, Label> map = labels.get(name);
    if (map != null) {
      org.snipsnap.api.label.Label label = map.get(value);
      label.remove();
      map.remove(value);
    }
  }

  private Label createDefaultLabel(String name, String value) {
    org.snipsnap.api.label.Label label = (org.snipsnap.api.container.Components.getComponent(LabelManager.class)).getDefaultLabel();
    label.setName(name);
    label.setValue(value);
    return label;
  }

  private org.snipsnap.api.label.Label createLabel(String type, String name, String value) {
    // TODO: ? throw an exception (e.g. LabelTypeUnkownException ) ?
    org.snipsnap.api.label.Label label = (Components.getComponent(LabelManager.class)).getLabel(type);
    if (label != null) {
      label.setName(name);
      label.setValue(value);

    } else {
      System.err.println("Labels: Label not found: "+type);
    }
    return label;
  }

  private void deserialize(org.snipsnap.api.snip.Snip snip, String labelString) {
    labels = new HashMap<>();
    if (null == labelString || "".equals(labelString)) {
      return;
    }

    StringTokenizer tokenizer = new StringTokenizer(labelString, "|");
    while (tokenizer.hasMoreTokens()) {
      String labelToken = tokenizer.nextToken();
      String[] data = StringUtil.split(labelToken, ":");
      //System.out.println("Data="+data);
      if (data.length == 3) {
        org.snipsnap.api.label.Label label = createLabel(data[0], data[1], data[2]);
        label.setSnip(snip);
        addLabel(label);
      } else {
        System.err.println("Labels: Broken Label: '" + labelToken + "' ignored");
      }
    }
    return;
  }

  private String serialize() {
    if (null == this.labels || this.labels.isEmpty()) {
      return "";
    }

    StringBuffer linkBuffer = new StringBuffer();
    Iterator<Map.Entry<String, Map<String, Label>>> iterator = this.labels.entrySet().iterator();
    while (iterator.hasNext()) {
      Map.Entry<String, Map<String, Label>> entry = iterator.next();
      String name = entry.getKey();
      Map<String, Label> map = entry.getValue();
      for (org.snipsnap.api.label.Label label : map.values()) {
        String type = label.getType();
        String value = label.getValue();
        linkBuffer.append(type);
        linkBuffer.append(":");
        linkBuffer.append(name);
        linkBuffer.append(":");
        linkBuffer.append(value);

        linkBuffer.append("|");
      }
    }
    //System.out.println("serialize = "+linkBuffer.toString());
    // remove last '|'
    if (linkBuffer.length() > 0) {
      linkBuffer.setLength(linkBuffer.length() - 1);
    }
    return linkBuffer.toString();
  }

  public String toString() {
    // always force serialization to ensure changed labels are reflected
    return (cache = serialize());
  }
}
