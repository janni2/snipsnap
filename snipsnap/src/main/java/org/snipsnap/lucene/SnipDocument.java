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

package org.snipsnap.lucene;

import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.radeox.api.engine.RenderEngine;
import org.radeox.api.engine.WikiRenderEngine;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.context.BaseInitialRenderContext;
import org.radeox.engine.context.BaseRenderContext;
import org.radeox.filter.LinkTestFilter;
import org.radeox.filter.context.BaseFilterContext;
import org.snipsnap.snip.label.Indexable;
import org.snipsnap.api.snip.Snip;

import java.io.Reader;
import java.io.Writer;

/**
 * Describes a snip for the index.
 *
 * @author Stephan J. Schmidt
 */
public class SnipDocument {
  /** Holds the name of the snip as it is, the other fields are split into words. */
  public final static String ID = "id";

  public static Document create(Snip snip) {
    Document document = new Document();
    document.add(new StringField(ID, snip.getName(), Field.Store.NO));
    add(document, "content", snip.getContent());
    document.add(new TextField("title", snip.getName(), Field.Store.YES));
    add(document, "author", snip.getCUser());
    add(document, "muser", snip.getMUser());
    add(document, "owner", snip.getOwner().getName());
    for (Object label : snip.getLabels().getAll()) {
      ((Indexable) label).index(document);
    }

    // find all links to other snips
    LinkTestFilter linkDetector = new LinkTestFilter();
    linkDetector.setInitialContext(new BaseInitialRenderContext());
    BaseFilterContext context = new BaseFilterContext();
    context.setRenderContext(new BaseRenderContext());
    context.getRenderContext().setRenderEngine(new ReferenceRenderEngine(document));
    linkDetector.filter(snip.getContent(), context);
    return document;
  }

  public static void add(Document document, String name, String value) {
    if (null != name && null != value) {
      document.add(new TextField(name, value, Field.Store.NO));
    }
  }

  private static class ReferenceRenderEngine implements RenderEngine, WikiRenderEngine {
    private final Document document;

    private ReferenceRenderEngine(Document document) {
      this.document = document;
    }

    public String getName() {
      return "ReferenceRenderEngine";
    }

    public String render(String content, RenderContext context) {
      return "";
    }

    public void render(Writer out, String content, RenderContext context) {
    }

    public String render(Reader in, RenderContext context) {
      return "";
    }

    public boolean exists(String name) {
      return true;
    }

    public boolean showCreate() {
      return true;
    }

    public void appendLink(StringBuffer buffer, String name, String view, String anchor) {
      add(document, "reference", name);
    }

    public void appendLink(StringBuffer buffer, String name, String view) {
      add(document, "reference", name);
    }

    public void appendCreateLink(StringBuffer buffer, String name, String view) {
      add(document, "reference", name);
    }
  }
}
