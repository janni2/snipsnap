package org.snipsnap.snip.storage;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.snip.attachment.storage.FileAttachmentStorage;
import org.snipsnap.versioning.VersionInfo;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {
  @TempDir
  Path directory;

  private final FileSnipStorage storage = new FileSnipStorage();

  @BeforeEach
  void setUp() {
    SnipTestSupport.startComponents();
    Application app = Application.forceGet();
    app.storeObject(Application.OID, "test");
    app.setUser(new User("admin", "secret", ""));
    app.setConfiguration((Configuration) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Configuration.class},
      (proxy, method, args) -> switch (method.getName()) {
        case "getFilePath" -> new File(directory.toFile(), "snips");
        case "getFileStore" -> directory.toString();
        case "getEncoding" -> "UTF-8";
        case "getAdminLogin" -> "admin";
        default -> throw new UnsupportedOperationException(method.getName());
      }));
  }

  @AfterEach
  void forgetWiki() {
    Application.forceGet();
  }

  @Test
  void snipsAreStoredWithEverything() {
    storage.storageCreate("Parent", "");
    Snip snip = storage.storageCreate("Parent/Käse", "erste Fassung");
    snip.setParentName("Parent");
    snip.setContent("zweite Fassung äöü €\n");
    storage.storageStore(snip);

    List<Snip> all = storage.storageAll("test");
    assertEquals(2, all.size());
    Snip loaded = all.stream().filter(found -> found.getName().equals("Parent/Käse")).findFirst().orElseThrow();
    assertEquals("zweite Fassung äöü €\n", loaded.getContent());
    assertEquals("Parent", loaded.getParentName());
    assertEquals("admin", loaded.getCUser());
    assertEquals(snip.getCTime(), loaded.getCTime());
  }

  @Test
  void removedSnipIsKeptWithAnotherName() throws Exception {
    Snip snip = storage.storageCreate("Seite", "Text");
    storage.storageRemove(snip);
    assertTrue(storage.storageAll("test").isEmpty());
    assertEquals("Text", new String(Files.readAllBytes(directory.resolve("snips/Seite/content.txt.removed")), "UTF-8"));
  }

  @Test
  void versionsAreSortedFromNewToOld() {
    Snip snip = storage.storageCreate("Seite", "");
    assertTrue(storage.getVersionHistory(snip).isEmpty());
    for (int version = 1; version <= 11; version++) {
      snip.setVersion(version);
      snip.setContent("x".repeat(version));
      storage.storeVersion(snip);
    }
    List<VersionInfo> history = storage.getVersionHistory(snip);
    assertEquals(List.of(11, 10, 9), history.stream().limit(3).map(VersionInfo::getVersion).toList());
    assertEquals(11, history.get(0).getSize());
    assertEquals("xx", storage.loadVersion(snip, 2).getContent());
    assertNull(storage.loadVersion(snip, 12));
  }

  @Test
  void attachedFileCannotReplaceTheSnip() {
    for (String name : List.of("content.txt", "Content.TXT", "metadata.properties", "content.txt.bck", "version", "content.txt.")) {
      assertThrows(IllegalArgumentException.class, () -> FileAttachmentStorage.resolve(directory.toFile(), "Seite/" + name), name);
    }
    assertEquals("versions.txt", FileAttachmentStorage.resolve(directory.toFile(), "Seite/versions.txt").getName());
  }

  @Test
  void usersAreStored() {
    FileUserStorage users = new FileUserStorage();
    assertEquals(0, users.storageUserCount());
    User user = users.storageCreate("ben", "secret", "ben@example.com");
    user.setEmail("other@example.com");
    users.storageStore(user);
    assertEquals("other@example.com", users.storageLoad("ben").getEmail());
    assertEquals(user.getPasswd(), users.storageLoad("ben").getPasswd());
    assertNull(users.storageLoad("../ben"));
    assertEquals(1, users.storageUserCount());
    users.storageRemove(user);
    assertNull(users.storageLoad("ben"));
  }
}
