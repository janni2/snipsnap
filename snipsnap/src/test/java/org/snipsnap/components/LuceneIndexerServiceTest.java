package org.snipsnap.components;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.config.Globals;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipTestSupport;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LuceneIndexerServiceTest extends SnipTestSupport {
  @TempDir
  Path directory;

  private final List<Snip> snips = new ArrayList<>();
  private String fileStore;
  private LuceneIndexerService index;

  @BeforeEach
  public void createIndex() {
    startComponents();
    Globals config = Application.get().getConfiguration();
    fileStore = config.getGlobals().getProperty(Globals.APP_FILE_STORE);
    config.setGlobal(Globals.APP_FILE_STORE, directory.toString());
    SnipSpace space = (SnipSpace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{SnipSpace.class},
      (proxy, method, args) -> "getAll".equals(method.getName()) ? snips : null);
    index = new LuceneIndexerService(new StaticListableBeanFactory(Map.of("space", space)).getBeanProvider(SnipSpace.class), Application.get().getConfiguration());
  }

  @AfterEach
  public void restoreConfiguration() {
    Application.get().getConfiguration().setGlobal(Globals.APP_FILE_STORE, fileStore);
  }

  private Snip add(String name, String content) {
    Snip snip = SnipFactory.createSnip(name, content);
    snip.setLabels(new Labels());
    snip.setCUser("anna");
    snip.setMUser("anna");
    snip.setOUser("anna");
    snips.add(snip);
    return snip;
  }

  private Set<String> find(String query) {
    return Set.copyOf(index.search(query, 10).getNames());
  }

  @Test
  public void testOtherFormsOfAWord() {
    add("A", "Wir haben die Entscheidungen zu den Servern und Häusern notiert.");
    add("B", "We decided to deploy the libraries weekly.");
    for (String query : List.of("Entscheidung", "Server", "Haus", "Häuser")) {
      assertEquals(Set.of("A"), find(query), query);
    }
    for (String query : List.of("library", "deployed", "deploying", "decide")) {
      assertEquals(Set.of("B"), find(query), query);
    }
    assertEquals(Set.of(), find("Bibliothek"));
  }

  @Test
  public void testTheTitleCountsMore() {
    add("Notes", "The buildserver, our buildserver, is a buildserver.");
    add("Buildserver", "It stands in room 7, together with some other machines that nobody needs anymore.");
    assertEquals(List.of("Buildserver", "Notes"), index.search("buildserver", 10).getNames());
    assertEquals(List.of("Buildserver", "Notes"), index.search("buildservers", 10).getNames());
  }

  @Test
  public void testTheEnteredFormCountsMore() {
    add("A", "Das Haus am See.");
    add("B", "Die Häuser am See.");
    assertEquals(List.of("A", "B"), index.search("Haus", 10).getNames());
    assertEquals(List.of("B", "A"), index.search("Häuser", 10).getNames());
  }

  @Test
  public void testSyntax() {
    add("A", "red green");
    add("B", "red blue");
    assertEquals(Set.of("A"), find("+red -blue"));
    assertEquals(Set.of("A"), find("\"red green\""));
    assertEquals(Set.of(), find("\"green red\""));
    assertEquals(Set.of("B"), find("blu*"));
    assertEquals(Set.of("B"), find("What is (blue?"));
    assertEquals(2, index.search("red", 1).getCount());
  }

  @Test
  public void testThemesAreNotFound() {
    add("SnipSnap/themes/Clear Blue/css", "a { order: 1 }");
    add("SnipSnap/themes", "The order of the themes");
    SearchResult found = index.search("order", 10);
    assertEquals(List.of("SnipSnap/themes"), found.getNames());
    assertEquals(1, found.getCount());
  }

  @Test
  public void testChangesAreFound() {
    Snip snip = add("A", "first");
    index.index(snip);
    snip.setContent("second");
    index.index(snip);
    assertEquals(Set.of(), find("first"));
    assertEquals(Set.of("A"), find("second"));
    index.removeIndex(snip);
    assertEquals(Set.of(), find("second"));
  }

  @Test
  public void testAnIndexOfAnOlderVersionIsReplaced() throws IOException {
    add("A", "Entscheidungen");
    try (Directory files = FSDirectory.open(Application.get().getConfiguration().getIndexPath().toPath());
         IndexWriter writer = new IndexWriter(files, new IndexWriterConfig(new StandardAnalyzer()))) {
      Document document = new Document();
      document.add(new TextField("title", "Entscheidung", Field.Store.YES));
      writer.addDocument(document);
    }
    assertEquals(Set.of("A"), find("Entscheidung"));
  }
}
