package org.snipsnap.snip.storage;

import junit.framework.TestCase;
import org.h2.jdbcx.JdbcDataSource;
import org.snipsnap.app.JDBCApplicationStorage;
import org.snipsnap.jdbc.Tables;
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
import java.util.concurrent.CountDownLatch;
import java.util.Properties;

public class JDBCStorageTest extends TestCase {
  private DataSource dataSource;
  private Object oldOid;
  private User oldUser;

  protected DataSource createDataSource() throws Exception {
    JdbcDataSource h2 = new JdbcDataSource();
    h2.setURL("jdbc:h2:mem:" + getName() + ";DB_CLOSE_DELAY=-1");
    return h2;
  }

  protected void setUp() throws Exception {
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

  protected void tearDown() {
    Application.get().storeObject(Application.OID, oldOid);
    Application.get().setUser(oldUser);
  }

  public void testApplications() {
    JDBCApplicationStorage storage = new JDBCApplicationStorage(dataSource);
    Properties created = storage.createApplication("Wiki", "/");
    assertEquals(created, storage.getApplications().get("/"));
    storage.removeApplication(created.getProperty("OID"));
    assertTrue(storage.getApplications().isEmpty());
  }

  public void testUsers() {
    JDBCUserStorage storage = new JDBCUserStorage(dataSource);
    storage.storageCreate("fred", "password", "fred@example.com");
    User user = storage.storageLoad("fred");
    assertTrue("hash is not hashed again", user.getPasswd().equals(storage.storageLoad("fred").getPasswd()));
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
    assertEquals("_ is no wildcard", 1, storage.match("some_").length);
    assertEquals(2, storage.match("some").length);
    assertEquals(3, storage.match("a", "z").length);

    storage.storageRemove(snip);
    assertNull(storage.storageLoad("some_Page"));
  }

  public void testWeblogPosts() {
    JDBCSnipStorage storage = new JDBCSnipStorage(dataSource);
    for (String name : List.of("blog", "blog/2004-08-01/1", "blog/2004-08-02/1", "blog/2004-08-02/2", "blog/2004-09-01/1",
      "other/2004-08-01/1", "2003-01-01")) {
      storage.storageCreate(name, "content");
    }
    new JdbcTemplate(dataSource).update("UPDATE Snip SET parentSnip='blog' WHERE name='2003-01-01'");

    assertEquals("newest first, then those with the old names",
      List.of("blog/2004-08-02/2", "blog/2004-08-02/1", "blog/2004-08-01/1", "2003-01-01"),
      names(storage.storageByDateInName("blog", "2003-01-01", "2004-08-03")));
  }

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
    assertNull(versions.loadVersion(snip, 3));
  }
}
