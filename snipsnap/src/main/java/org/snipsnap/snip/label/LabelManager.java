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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.container.Service;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import org.snipsnap.api.label.Label;

/**
 * Manages the creation and finding of labels, e.g. by type.
 * Delivers a plugin structure to easily add labels.
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class LabelManager {
  private static final Logger LOG = LoggerFactory.getLogger(LabelManager.class);

  private Map<String, Class<?>> typeMap;

  public LabelManager() {
    typeMap = new HashMap<>();
    Iterator<Label> labelTypes = Service.providers(Label.class).iterator();
    while (labelTypes.hasNext()) {
      Label label = labelTypes.next();
      addLabelType(label.getType(), label.getClass());
    }
  }

  private void addLabelType(String name, Class<?> labelClass) {
    typeMap.put(name, labelClass);
  }

  public Label getLabel(String type) {
    if (null == type) {
      return null;
    }
    Class<?> labelClass = typeMap.get(type);
    if (null == labelClass) {
      return null;
    }
    Label label = null;
    try {
      label = (Label) labelClass.newInstance();
      label.create();
    } catch (Exception e) {
      LOG.warn("label class of type {} could not be instantiated.", type, e);
    }
    return label;
  }

  /** The label for a name and a value without anything special. */
  public Label getDefaultLabel() {
    return new SnipLabel();
  }

  public Set<String> getTypes() {
    return typeMap.keySet();
  }
}
