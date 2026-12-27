package org.snipsnap.snip.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.h2.jdbcx.JdbcDataSource;
import org.snipsnap.app.JDBCApplicationStorage;
import org.snipsnap.jdbc.Tables;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.user.PasswordHash;
import org.snipsnap.user.Roles;
import org.snipsnap.versioning.JDBCVersionStorage;
import org.snipsnap.versioning.VersionInfo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class JDBCStorageTest {
  private DataSource dataSource;
  private Object oldOid;
  private User oldUser;

  protected DataSource createDataSource() throws Exception {
    JdbcDataSource h2 = new JdbcDataSource();
    h2.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    return h2;
  }

  @BeforeEach
  protected void setUp() throws Exception {
    SnipTestSupport.startComponents();
    dataSource = createDataSource();
    Tables.create(dataSource);
    Application app = Application.get();
    oldOid = app.getObject(Application.OID);
    oldUser = app.getUser();
    app.storeObject(Application.OID, "test");
    User admin = new User("admin", "secret", "");
    admin.setRoles(new Roles(Roles.ADMIN));
    app.setUser(admin);
  }

  @AfterEach
  protected void tearDown() {
    Application.get().storeObject(Application.OID, oldOid);
    Application.get().setUser(oldUser);
  }

  @Test
  public void testApplications() {
    JDBCApplicationStorage storage = new JDBCApplicationStorage(dataSource);
    Properties created = storage.createApplication("Wiki", "/");
    assertEquals(created, storage.getApplications().get("/"));
    storage.removeApplication(created.getProperty("OID"));
    assertTrue(storage.getApplications().isEmpty());
  }

  @Test
  public void testUsers() {
    JDBCUserStorage storage = new JDBCUserStorage(dataSource);
    storage.storageCreate("fred", "password", "fred@example.com");
    User user = storage.storageLoad("fred");
    assertTrue(user.getPasswd().equals(storage.storageLoad("fred").getPasswd()), "hash is not hashed again");
    assertTrue(PasswordHash.matches("password", user.getPasswd()));

    user.setRoles(new Roles("Editor"));
    user.setEmail("new@example.com");
    storage.storageStore(user);
    user = storage.storageLoad("fred");
    assertEquals("new@example.com", user.getEmail());
    assertTrue(user.getRoles().contains("Editor"));
    assertEquals(1, storage.storageUserCount());
    assertEquals(1, storage.storageAll().size());

    storage.storageRemove(user);
    assertNull(storage.storageLoad("fred"));
  }

  @Test
  public void testSnips() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    storage.storageCreate("Parent", "p");
    Snip snip = storage.storageCreate("some_Page", "content");
    storage.storageCreate("someXPage", "other");
    snip.setContent("changed");
    snip.setViewCount(7);
    storage.storageStore(snip);

    new JdbcTemplate(dataSource).update("UPDATE Snip SET parentSnip='Parent' WHERE name='some_Page'");

    // nothing cached
    storage = new JDBCSnipStorage(dataSource);
    snip = storage.storageLoad("SOME_page");
    assertEquals("some_Page", snip.getName());
    assertEquals("changed", snip.getContent());
    assertEquals(7, snip.getViewCount());
    assertEquals("admin", snip.getOUser());
    assertSame(snip, storage.storageLoad("some_Page"));
    assertNull(storage.storageLoad("missing"));

    assertEquals(3, storage.storageCount());
    assertEquals(3, storage.storageAll().size());
    assertSame(snip, storage.storageByHotness(1).get(0));
    assertEquals(3, storage.storageByUser("admin").size());
    assertEquals(3, storage.storageByDateSince(new Timestamp(0)).size());
    assertEquals(2, storage.storageByRecent("test", 2).size());
    assertEquals(1, storage.storageByParent(storage.storageLoad("Parent")).size());
    assertEquals(1, storage.match("some_").length, "_ is no wildcard");
    assertEquals(2, storage.match("some").length);
    assertEquals(3, storage.match("a", "z").length);

    storage.storageRemove(snip);
    assertNull(storage.storageLoad("some_Page"));
  }

  @Test
  public void testWeblogPosts() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    for (String name : List.of("blog", "blog/2004-08-01/1", "blog/2004-08-02/1", "blog/2004-08-02/2", "blog/2004-09-01/1",
      "other/2004-08-01/1", "2003-01-01")) {
      storage.storageCreate(name, "content");
    }
    new JdbcTemplate(dataSource).update("UPDATE Snip SET parentSnip='blog' WHERE name='2003-01-01'");

    assertEquals(List.of("blog/2004-08-02/2", "blog/2004-08-02/1", "blog/2004-08-01/1", "2003-01-01"),
      names(storage.storageByDateInName("blog", "2003-01-01", "2004-08-03")),
      "newest first, then those with the old names");
  }

  @Test
  public void testSameSnipForAllRequests() throws Exception {
    new JDBCSnipStorage(dataSource).storageCreate("Shared", "content");
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    Set<Snip> loaded = Collections.newSetFromMap(Collections.synchronizedMap(new IdentityHashMap<>()));
    CountDownLatch start = new CountDownLatch(1);
    List<Thread> requests = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      Thread request = new Thread(() -> {
        Application.get().storeObject(Application.OID, "test");
        try {
          start.await();
        } catch (InterruptedException e) {
          return;
        }
        loaded.add(storage.storageLoad("Shared"));
      });
      requests.add(request);
      request.start();
    }
    start.countDown();
    for (Thread request : requests) {
      request.join();
    }
    assertEquals(1, loaded.size());
  }

  private static List<String> names(List<Snip> snips) {
    return snips.stream().map(Snip::getName).toList();
  }

  @Test
  public void testVersions() {
    JDBCVersionStorage versions = new JDBCVersionStorage(dataSource);
    Snip snip = new JDBCSnipStorage(dataSource).storageCreate("Page", "one");
    snip.setVersion(1);
    versions.storeVersion(snip);
    snip.setVersion(2);
    snip.setContent("two two");
    versions.storeVersion(snip);

    List<VersionInfo> history = versions.getVersionHistory(snip);
    assertEquals(2, history.size());
    assertEquals(2, history.get(0).getVersion());
    assertEquals("one", versions.loadVersion(snip, 1).getContent());

    snip.setContent("replaced");
    versions.storeVersion(snip);
    assertEquals(2, versions.getVersionHistory(snip).size());
    assertEquals("replaced", versions.loadVersion(snip, 2).getContent());
    assertNull(versions.loadVersion(snip, 3));
  }

  @Test
  public void testSimilarNames() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    storage.storageCreate("Zwolf", "without dots");
    Snip dots = storage.storageCreate("Zw\u00f6lf", "with dots");
    dots.setContent("changed");
    storage.storageStore(dots);

    storage = new JDBCSnipStorage(dataSource);
    assertEquals("without dots", storage.storageLoad("zwolf").getContent());
    assertEquals("changed", storage.storageLoad("ZW\u00d6LF").getContent());
    storage.storageRemove(storage.storageLoad("Zwolf"));
    assertEquals(1, storage.storageCount());
  }

  @Test
  public void testSharpS() {
    new JDBCSnipStorage(dataSource).storageCreate("Stra\u00dfe", "content");
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    assertEquals(1, storage.match("Stra\u00dfe").length);
    assertEquals("content", storage.storageLoad("Stra\u00dfe").getContent());
  }

  @Test
  public void testSimilarLogins() {
    JDBCUserStorage storage = new JDBCUserStorage(dataSource);
    storage.storageCreate("muller", "one", "");
    storage.storageCreate("m\u00fcller", "two", "");
    assertTrue(PasswordHash.matches("one", storage.storageLoad("muller").getPasswd()));
    assertTrue(PasswordHash.matches("two", storage.storageLoad("m\u00fcller").getPasswd()));
    assertNull(storage.storageLoad("MULLER"));
  }

  @Test
  public void testLongContent() {
    String text = "0123456789".repeat(20000) + " \u00e4 \u20ac \ud83d\ude00";
    Snip snip = new JDBCSnipStorage(dataSource).storageCreate("Long", text);
    assertEquals(text, new JDBCSnipStorage(dataSource).storageLoad("Long").getContent());
    JDBCVersionStorage versions = new JDBCVersionStorage(dataSource);
    versions.storeVersion(snip);
    assertEquals(text, versions.loadVersion(snip, snip.getVersion()).getContent());
  }

  @Test
  public void testTimes() {
    Snip snip = new JDBCSnipStorage(dataSource).storageCreate("Page", "content");
    Timestamp time = Timestamp.valueOf("2004-08-01 12:30:15.678");
    snip.setMTime(time);
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    storage.storageStore(snip);
    assertEquals(time, storage.storageLoad("Page").getMTime());
  }

  /** For example if a page was imported before its parent. */
  @Test
  public void testMissingParentIsKept() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    Snip snip = storage.storageCreate("comment-Missing-1", "content");
    snip.setParentName("Missing");
    snip.setCommentedName("Missing");
    storage.storageStore(snip);
    snip = new JDBCSnipStorage(dataSource).storageLoad("comment-Missing-1");
    assertEquals("Missing", snip.getParentName());
    assertEquals("Missing", snip.getCommentedName());
  }

  @Test
  public void testOrder() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    storage.storageCreate("blog", "");
    for (String name : List.of("blog-b", "blog/2004-08-01/1", "blog/a", "blogs", "Blog/B", "blog a")) {
      storage.storageCreate(name, "");
    }
    storage = new JDBCSnipStorage(dataSource);
    assertEquals(List.of("Blog/B", "blog", "blog a", "blog-b", "blog/2004-08-01/1", "blog/a", "blogs"),
      names(storage.storageAll()));
    assertEquals(List.of("Blog/B", "blog/2004-08-01/1", "blog/a"), names(List.of(storage.match("blog/"))));
    assertEquals(List.of("blog/2004-08-01/1"), names(List.of(storage.match("blog/2004-", "blog/2005-"))));
  }
}
