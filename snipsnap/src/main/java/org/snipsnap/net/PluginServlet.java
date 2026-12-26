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
package org.snipsnap.net;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.label.Label;
import groovy.text.SimpleTemplateEngine;
import groovy.text.Template;
import org.snipsnap.snip.label.TypeLabel;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;
import org.snipsnap.user.Security;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Writer;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.plugin.ServletPlugin;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;

public class PluginServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(PluginServlet.class);

  private Map<String, String> extTypeMap = new HashMap<>();
  private Map<String, ServletPlugin> servletCache = new HashMap<>();

  private final static Roles EXEC_ROLES = new Roles(Roles.ADMIN);

  SimpleTemplateEngine templateEngine = new SimpleTemplateEngine();

  public void init() throws ServletException {
    super.init();

    // currently supported script types (with extensions)
    extTypeMap.put(".gsp", "text/gsp");
    extTypeMap.put(".groovy", "text/groovy");
  }

  protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    // get actual name of the plugin to call
    String pluginName = (String) request.getAttribute("jakarta.servlet.include.path_info");
    if (null == pluginName) {
      pluginName = request.getPathInfo();
    }

    if (pluginName.startsWith("/")) {
      pluginName = pluginName.substring(1);
    }

    // check for the plugin in the snip space which overrides other plugins
    SnipSpace space = Components.getComponent(SnipSpace.class);
    if (space.exists(pluginName)) {
      Snip snip = space.load(pluginName);
      // only execute plugins who are locked by an Admin
      if (Security.existsPermission(Permissions.EDIT_SNIP, snip, EXEC_ROLES)) {
        String mimeType = getMIMEType(snip);
        if ("text/gsp".equalsIgnoreCase(mimeType)) {
          BufferedWriter writer = new BufferedWriter(response.getWriter());
          try {
            handleGroovyTemplate(snip.getContent(), writer);
          } catch (Exception e) {
            writer.write("<span class=\"error\">" + e.getLocalizedMessage() + "</span>");
          }
          writer.flush();
        } else {
          // plugins of types other than text/gsp are included into the response
          RequestDispatcher dispatcher = request.getRequestDispatcher("/raw/" + pluginName);
          dispatcher.include(request, response);
        }
        return;
      }
    }

    // check for registered plugins
    Map<String, String> plugins = ServletPluginLoader.getPlugins();
    if (plugins.containsKey(pluginName)) {
      String handlerMIMEType = plugins.get(pluginName);

      // try to find a mime type for the requested plugin
      if (null == handlerMIMEType) {
        int extIndex = pluginName.indexOf(".");
        if (extIndex != -1) {
          handlerMIMEType = extTypeMap.get(pluginName.substring(extIndex));
        }
      }

      if ("text/gsp".equalsIgnoreCase(handlerMIMEType)) {
        BufferedWriter writer = new BufferedWriter(response.getWriter());
        try {
          handleGroovyTemplate(getTemplateSource(pluginName), writer);
        } catch (Exception e) {
          LOG.error("error in a Groovy template", e);
          writer.write("<span class=\"error\">" + e.getLocalizedMessage() + "</span>");
        }
        writer.flush();
        return;
      } else {
        // a non-script plugin (i.e. servlet or simply a file)
        ServletPlugin servletPlugin = servletCache.get(pluginName);
        if (null == servletPlugin) {
          try {
            servletPlugin = getServletPlugin(pluginName);
            servletCache.put(pluginName, servletPlugin);
          } catch (Exception e) {
            // ignore plugins not found ...
          }
        }

        // a servlet plugin is executed, everything else is included into the response
        if (null != servletPlugin) {
          try {
            servletPlugin.service(request, response);
          } catch (Exception e) {
            LOG.warn("error while executing servlet plugin", e);
            throw new ServletException("error while executing servlet plugin", e);
          }
        } else {
          if (null != handlerMIMEType) {
            response.setContentType(handlerMIMEType);
          }
          OutputStream out = response.getOutputStream();
          InputStream fileIs = PluginServlet.class.getResourceAsStream("/" + pluginName);
          if (null != fileIs) {
            byte[] buffer = new byte[1024];
            int bytes = 0;
            while ((bytes = fileIs.read(buffer)) != -1) {
              out.write(buffer, 0, bytes);
            }
            out.flush();
          } else {
            throw new ServletException("unable to load servlet plugin: not found");
          }
        }
        return;
      }
    }

    response.sendError(HttpServletResponse.SC_FORBIDDEN);
  }

  private ServletPlugin getServletPlugin(String pluginName) throws Exception {
    Class<?> pluginClass = Class.forName(pluginName);
    return (ServletPlugin) pluginClass.newInstance();
  }

  private String getMIMEType(Snip snip) {
    Collection<Label> mimeTypes = snip.getLabels().getLabels("TypeLabel");
    if (!mimeTypes.isEmpty()) {
      for (Label label : mimeTypes) {
        TypeLabel mimeType = (TypeLabel) label;
        return mimeType.getTypeValue();
      }
    }
    return null;
  }

  private void handleGroovyTemplate(String source, Writer out) throws Exception {
    try {
      Template groovyTemplate = templateEngine.createTemplate(source);
      groovyTemplate.make(Application.get().getParameters()).writeTo(out);
    } catch (Error e) {
      LOG.error("error in a Groovy template", e);
      throw new ServletException("groovy error", e);
    }
  }

  /**
   * Read the template source from either a snip or if not existent try the
   * jar/classpath based file read.
   *
   * @param name the name of the resource to load
   * @return a string with the template source
   * @throws IOException
   */
  private String getTemplateSource(String name) throws IOException {
    InputStream resource = getClass().getResourceAsStream("/" + name);
    if (null != resource) {
      // if there is no snip to load, try jar/classpath based file read
      BufferedReader reader = new BufferedReader(new InputStreamReader(resource));
      StringBuilder content = new StringBuilder();
      char buffer[] = new char[1024];
      int length = 0;
      while ((length = reader.read(buffer)) != -1) {
        content.append(buffer, 0, length);
      }
      return content.toString();
    }

    throw new IOException("unable to load template source: '" + name + "'");
  }
}
