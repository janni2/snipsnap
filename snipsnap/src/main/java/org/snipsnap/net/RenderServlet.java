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
import org.radeox.util.Encoder;
import org.radeox.util.Service;
import org.snipsnap.graph.ContentRenderer;
import org.snipsnap.graph.HorizontalContentRenderer;
import org.snipsnap.graph.builder.StringTreeBuilder;
import org.snipsnap.graph.builder.TreeBuilder;
import org.snipsnap.graph.context.UrlContext;
import org.snipsnap.graph.graph.Node;
import org.snipsnap.graph.graph.Tree;
import org.snipsnap.graph.renderer.HtmlMapRenderer;
import org.snipsnap.graph.renderer.Renderer;
import org.snipsnap.api.app.Application;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Render special content added to a temporary store. This is used for the
 * graph macro. The main use is to add content to the page that is retrieved
 * by img tags or similar.
 *
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class RenderServlet extends HttpServlet {
  private static final Logger LOG = LoggerFactory.getLogger(RenderServlet.class);

  private final static String RENDER_ID = "__render_id";

  private static Map<String, Object> contentMap = Collections.synchronizedMap(new HashMap<>());
  private static Map<String, ContentRenderer> handlers = new HashMap<>();
  private final static ContentRenderer DEFAULT_HANDLER = new HorizontalContentRenderer();

  private final static Map<String, Object> CTOR = new HashMap<>();
  /**
   * Initialize the render servlet by loading the content handlers.
   */
  static {
    Iterator<ContentRenderer> contentRenderer =
            Service.providers(ContentRenderer.class).iterator();
    while (contentRenderer.hasNext()) {
      ContentRenderer renderer = contentRenderer.next();
      handlers.put(renderer.getName(), renderer);
    }
  }


  /**
   * Add content to the temporary store and return an id that can be used to select
   * the content later. The graph macro uses this to store the graph description
   * here which is then handed over to the rendering handler to translate to an image.
   * The id will persist until content for the same name is added.
   * <p/>
   * Example:
   * &lt;img src="/exec/render?id=XXXX&handler=YYYY"/&gt;
   *
   * @param content the textual content to be rendered
   * @return an it to add to the url for retrieving the rendered content
   */
  public static String addContent(String name, String content) {
    Application app = Application.get();
    String baseId = RENDER_ID + name;
    String renderId = null;
    synchronized (contentMap) {
      String key = null;
      int add = 0;
      do {
        key = String.valueOf(baseId + add++);
      } while (app.getObject(key) != null);
      // store a dummy to ensure the id is taken
      app.storeObject(key, "");
      // store content with corresponding id
      renderId = Integer.toHexString(key.hashCode());
      contentMap.put(renderId, content);
    }
    return renderId;
  }

  /** The library writes names and addresses into the map as they are. */
  static void escapeLinks(Node node) {
    String url = node.getAttribute("url");
    if (url != null) {
      ArrayList<?> attributes = node.getAttributeList();
      attributes.removeIf(attribute -> String.valueOf(attribute).startsWith(":url"));
      try {
        node.addAttribute(":url=" + Encoder.escapeUrl(url));
      } catch (IllegalArgumentException e) {
        LOG.debug("link in a diagram ignored: {}", e.getMessage());
      }
      // an entity would change the size of the box
      node.setName(node.getName().replace('"', '\''));
    }
    for (Object child : node.getChildrenList()) {
      escapeLinks((Node) child);
    }
  }

  public static String getImageMap(String renderId, String handler) {
    HtmlMapRenderer mapRenderer = new HtmlMapRenderer();
    TreeBuilder builder = new StringTreeBuilder((String) contentMap.get(renderId));
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    Renderer renderer = handlers.get(handler).getRenderer();
    if (null != renderer) {
      UrlContext context = new UrlContext(renderId, renderer);
      Tree tree = (Tree) builder.build();
      escapeLinks(tree.getRoot());
      mapRenderer.render(tree, out, context);
      try {
        out.flush();
        out.close();
      } catch (IOException e) {
        // ignore as this is unlikely to happen
        LOG.error("unable to write the diagram", e);
      }
      try {
        return out.toString(Application.get().getConfiguration().getEncoding());
      } catch (UnsupportedEncodingException e) {
        return out.toString();
      }
    } else {
      // we can't render the image map, so return comment
      return "<!-- image map not possible, missing renderer for handler: " + handler + " -->";
    }
  }


  public void doGet(HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {

    String handler = request.getParameter("handler");
    String id = request.getParameter("id");
    String content = (String) contentMap.get(id);

    ContentRenderer renderer = handlers.get(handler);
    if (null == renderer) {
      renderer = DEFAULT_HANDLER;
    }
    renderer.render(request, response, content);
  }
}