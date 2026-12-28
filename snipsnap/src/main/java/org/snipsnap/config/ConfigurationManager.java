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
package org.snipsnap.config;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipEvent;
import org.springframework.context.event.EventListener;

/**
 * Knows the configuration of the wiki and loads it again when its snip is changed.
 *
 * @author Matthias L. Jugel
 */
public class ConfigurationManager {
  private static final Logger LOG = LoggerFactory.getLogger(ConfigurationManager.class);

  private volatile Configuration configuration;

  /** @return null until the installation is finished */
  public Configuration get() {
    return configuration;
  }

  public void set(Configuration configuration) {
    this.configuration = configuration;
  }

  @EventListener
  public void reload(SnipEvent event) {
    if (configuration != null && event.type() == SnipEvent.Type.CHANGED
        && Configuration.SNIPSNAP_CONFIG.equals(event.snip().getName())) {
      try {
        LOG.info("reloading the configuration");
        configuration.load(new ByteArrayInputStream(event.snip().getContent().getBytes()));
      } catch (IOException e) {
        LOG.error("unable to reload the configuration", e);
      }
    }
  }
}
