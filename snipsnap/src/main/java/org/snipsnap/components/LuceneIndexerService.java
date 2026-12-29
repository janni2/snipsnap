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

package org.snipsnap.components;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexFormatTooOldException;
import org.apache.lucene.index.IndexNotFoundException;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.MultiFieldQueryParser;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.PrefixQuery;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.snipsnap.lucene.SnipDocument;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.snipsnap.api.snip.SnipSpace;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Keeps the index in the file store of the application.
 *
 * @author Stephan J. Schmidt
 */
public class LuceneIndexerService implements IndexerService {
  private static final Logger LOG = LoggerFactory.getLogger(LuceneIndexerService.class);

  private final static String LAYOUT = "layout";

  private interface Change {
    void apply(IndexWriter writer) throws IOException;
  }

  private final ObjectProvider<SnipSpace> space;
  private final Configuration config;

  /** @param space needs this service itself, so it can only be asked for later */
  public LuceneIndexerService(ObjectProvider<SnipSpace> space, Configuration config) {
    this.config = config;
    this.space = space;
  }

  public synchronized void rebuild(Collection<Snip> snips) throws IOException {
    write(IndexWriterConfig.OpenMode.CREATE, writer -> {
      for (Object snip : snips) {
        writer.addDocument(SnipDocument.create((Snip) snip));
      }
    });
  }

  public void index(Snip snip) {
    update(snip, writer -> writer.updateDocument(id(snip), SnipDocument.create(snip)));
  }

  public void removeIndex(Snip snip) {
    update(snip, writer -> writer.deleteDocuments(id(snip)));
  }

  private synchronized void update(Snip snip, Change change) {
    try {
      if (isUsable()) {
        write(IndexWriterConfig.OpenMode.APPEND, change);
      } else {
        // missing or written by an older version, this includes the changed snip
        rebuild(space.getObject().getAll());
      }
    } catch (IOException e) {
      LOG.warn("unable to update the index for {}", snip.getName(), e);
    }
  }

  private boolean isUsable() throws IOException {
    try (Directory directory = directory(); DirectoryReader reader = DirectoryReader.open(directory)) {
      return SnipDocument.LAYOUT.equals(reader.getIndexCommit().getUserData().get(LAYOUT));
    } catch (IndexNotFoundException | IndexFormatTooOldException e) {
      return false;
    }
  }

  private void write(IndexWriterConfig.OpenMode mode, Change change) throws IOException {
    try (Analyzer analyzer = SnipDocument.createAnalyzer();
         Directory directory = directory();
         IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(analyzer).setOpenMode(mode))) {
      change.apply(writer);
      writer.setLiveCommitData(Map.of(LAYOUT, SnipDocument.LAYOUT).entrySet());
    }
  }

  public SearchResult search(String queryString, int maxHits) {
    try (Analyzer analyzer = SnipDocument.createAnalyzer()) {
      Query query = parse(queryString, new MultiFieldQueryParser(
        SnipDocument.SEARCH_FIELDS.keySet().toArray(String[]::new), analyzer, SnipDocument.SEARCH_FIELDS));
      if (!isUsable()) {
        LOG.info("building a new index");
        rebuild(space.getObject().getAll());
      }
      return search(withoutThemes(query), maxHits);
    } catch (ParseException e) {
      LOG.info("unable to parse: '{}'", queryString.replaceAll("\\p{Cntrl}", " "));
    } catch (IOException e) {
      LOG.warn("unable to search the index", e);
    }
    return SearchResult.EMPTY;
  }

  /** Not everybody knows the syntax, "What is C++?" is meant as words. */
  private static Query parse(String query, QueryParser parser) throws ParseException {
    try {
      return parser.parse(query);
    } catch (ParseException e) {
      return parser.parse(QueryParser.escape(query));
    }
  }

  /** Style sheets have words like "order", but nobody looks for them. */
  private static Query withoutThemes(Query query) {
    return new BooleanQuery.Builder().add(query, BooleanClause.Occur.MUST)
      .add(new PrefixQuery(new Term(SnipDocument.ID, Configuration.SNIPSNAP_THEMES + "/")), BooleanClause.Occur.MUST_NOT).build();
  }

  private SearchResult search(Query query, int maxHits) throws IOException {
    try (Directory directory = directory(); DirectoryReader reader = DirectoryReader.open(directory)) {
      IndexSearcher searcher = new IndexSearcher(reader);
      int count = searcher.count(query);
      if (count == 0 || maxHits < 1) {
        return new SearchResult(new ArrayList<>(), count);
      }
      TopDocs hits = searcher.search(query, maxHits);
      List<String> names = new ArrayList<>();
      for (ScoreDoc hit : hits.scoreDocs) {
        names.add(searcher.storedFields().document(hit.doc).get("title"));
      }
      return new SearchResult(names, count);
    }
  }

  private static Term id(Snip snip) {
    return new Term(SnipDocument.ID, snip.getName());
  }

  private Directory directory() throws IOException {
    return FSDirectory.open(config.getIndexPath().toPath());
  }
}
