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

package org.snipsnap.container;

import org.radeox.util.Service;
import org.snipsnap.config.ConfigurationProxy;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.Collection;
import java.util.Iterator;

/**
 * Keeps the components in a Spring application context.
 */
public class SpringContainer implements Container {
  private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

  public void init() {
    boolean files = "file".equals(ConfigurationProxy.getInstance().getDatabase());
    context.register(ComponentConfiguration.class,
                     files ? FileStorageConfiguration.class : DatabaseStorageConfiguration.class);
    Iterator<Class<? extends Component>> plugins = Service.providerClasses(Component.class).iterator();
    while (plugins.hasNext()) {
      addComponent(plugins.next());
    }
    // components are created when they are needed, some of them only work in a complete installation
    context.addBeanFactoryPostProcessor(factory -> {
      for (String name : factory.getBeanDefinitionNames()) {
        factory.getBeanDefinition(name).setLazyInit(true);
      }
    });
    context.refresh();
    // ... except for plugins, nobody else asks for them
    context.getBeansOfType(Component.class);
  }

  public <T> T getComponent(Class<T> c) {
    return context.getBeanProvider(c).getIfAvailable();
  }

  public Object getComponent(String id) {
    return context.containsBean(id) ? context.getBean(id) : null;
  }

  public <T> Collection<T> findComponents(Class<T> c) {
    return context.getBeansOfType(c).values();
  }

  public boolean containsComponent(Class<?> c) {
    return context.getBeanNamesForType(c).length > 0;
  }

  public void addComponent(Class<?> c) {
    context.registerBean(c);
  }
}
