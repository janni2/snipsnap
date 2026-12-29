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
import org.snipsnap.api.label.Label;
import org.snipsnap.container.Service;

import java.util.List;

/**
 * Knows the types of labels and creates new ones.
 * Delivers a plugin structure to easily add labels.
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class LabelManager {
  private static final Logger LOG = LoggerFactory.getLogger(LabelManager.class);

  /** @return a new label, null if there is no such type */
  public static Label getLabel(String type) {
    for (Label known : Service.providers(Label.class)) {
      if (known.getType().equals(type)) {
        try {
          Label label = known.getClass().getDeclaredConstructor().newInstance();
          label.create();
          return label;
        } catch (ReflectiveOperationException e) {
          LOG.warn("label class of type {} could not be instantiated.", type, e);
        }
      }
    }
    return null;
  }

  public static List<String> getTypes() {
    return Service.providers(Label.class).stream().map(Label::getType).toList();
  }

  /** The label for a name and a value without anything special. */
  public static Label getDefaultLabel() {
    return new SnipLabel();
  }
}
