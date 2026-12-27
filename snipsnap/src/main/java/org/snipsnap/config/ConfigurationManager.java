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
import org.snipsnap.api.notification.Consumer;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.notification.Message;
import org.snipsnap.notification.MessageService;

/**
 * Knows the configuration of the wiki and loads it again when its snip is changed.
 *
 * @author Matthias L. Jugel
 */
public class ConfigurationManager implements Consumer {
  private static final Logger LOG = LoggerFactory.getLogger(ConfigurationManager.class);

  private volatile Configuration configuration;

  public ConfigurationManager(MessageService messages) {
    messages.register(this);
  }

  /** @return null until the installation is finished */
  public Configuration get() {
    return configuration;
  }

  public void set(Configuration configuration) {
    this.configuration = configuration;
  }

  public void consume(Message message) {
    if (null != configuration && Message.SNIP_MODIFIED.equals(message.getType())
        && message.getValue() instanceof Snip snip && Configuration.SNIPSNAP_CONFIG.equals(snip.getName())) {
      try {
        LOG.info("reloading the configuration");
        configuration.load(new ByteArrayInputStream(snip.getContent().getBytes()));
      } catch (IOException e) {
        LOG.error("unable to reload the configuration", e);
      }
    }
  }
}
