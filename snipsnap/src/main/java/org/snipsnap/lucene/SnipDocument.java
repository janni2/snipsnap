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

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.de.GermanAnalyzer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.analysis.miscellaneous.PerFieldAnalyzerWrapper;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.CustomNode;
import org.snipsnap.render.Markdown;
import org.snipsnap.snip.label.Indexable;
import org.snipsnap.api.snip.Snip;

import java.util.List;
import java.util.Map;


/**
 * Describes a snip for the index.
 *
 * @author Stephan J. Schmidt
 */
public class SnipDocument {
  /** Holds the name of the snip as it is, the other fields are split into words. */
  public final static String ID = "id";

  /** Has to be increased if snips are described in another way, then the index is built again. */
  public final static String LAYOUT = "2";

  private final static String TITLE = "title";
  private final static String CONTENT = "content";
  private final static String GERMAN = ".de";
  private final static String ENGLISH = ".en";

  /**
   * Where to search and how much a match counts. The words of a title say more than those of a text, and
   * a word as it was entered says more than another form of it.
   */
  public final static Map<String, Float> SEARCH_FIELDS = Map.of(
    TITLE, 4f, TITLE + GERMAN, 2f, TITLE + ENGLISH, 2f,
    CONTENT, 1f, CONTENT + GERMAN, .5f, CONTENT + ENGLISH, .5f);

  /**
   * Splits a text into words. Teams mix languages, so there is a field for the stems of the words in each of them,
   * which "Entscheidung" and "Entscheidungen" have in common.
   */
  public static Analyzer createAnalyzer() {
    Analyzer german = new GermanAnalyzer();
    Analyzer english = new EnglishAnalyzer();
    return new PerFieldAnalyzerWrapper(new StandardAnalyzer(), Map.of(
      TITLE + GERMAN, german, CONTENT + GERMAN, german,
      TITLE + ENGLISH, english, CONTENT + ENGLISH, english));
  }

  public static Document create(Snip snip) {
    Document document = new Document();
    document.add(new StringField(ID, snip.getName(), Field.Store.NO));
    document.add(new TextField(TITLE, snip.getName(), Field.Store.YES));
    add(document, CONTENT, snip.getContent());
    for (String language : List.of(GERMAN, ENGLISH)) {
      add(document, TITLE + language, snip.getName());
      add(document, CONTENT + language, snip.getContent());
    }
    add(document, "author", snip.getCUser());
    add(document, "muser", snip.getMUser());
    add(document, "owner", snip.getOwner().getName());
    for (Object label : snip.getLabels().getAll()) {
      ((Indexable) label).index(document);
    }

    // find all links to other snips
    Markdown.parse(snip.getContent()).accept(new AbstractVisitor() {
      @Override
      public void visit(CustomNode node) {
        if (node instanceof Markdown.PageLink link) {
          add(document, "reference", link.getPage());
        }
        super.visit(node);
      }
    });
    return document;
  }

  public static void add(Document document, String name, String value) {
    if (null != name && null != value) {
      document.add(new TextField(name, value, Field.Store.NO));
    }
  }
}
