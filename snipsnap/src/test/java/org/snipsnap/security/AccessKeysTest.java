package org.snipsnap.security;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.storage.FileAccessKeyStorage;
import org.snipsnap.snip.storage.JDBCAccessKeyStorage;
import org.snipsnap.user.DefaultUserManager;
import org.snipsnap.user.Roles;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.snipsnap.security.AccessKey.Purpose.AGENT;
import static org.snipsnap.security.AccessKey.Purpose.PROGRAM;

public class AccessKeysTest {
  private static final LocalDate TODAY = LocalDate.now();

  @TempDir
  Path directory;

  private final Map<String, User> users = new HashMap<>(Map.of("anna", new User("anna", "", ""), "ben", new User("ben", "", "")));
  private final UserStorage userStorage = (UserStorage) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{UserStorage.class},
    (proxy, method, arguments) -> switch (method.getName()) {
      case "storageLoad" -> users.get(arguments[0]);
      case "storageRemove" -> {
        users.remove(((User) arguments[0]).getLogin());
        yield null;
      }
      default -> throw new UnsupportedOperationException(method.getName());
    });
  private AccessKeyStorage storage;
  private AccessKeys keys;

  /** The storage in a database has to work without its table, as in a wiki that is older than the keys. */
  private void use(String kind) {
    if ("file".equals(kind)) {
      Application.forceGet().setConfiguration((Configuration) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[]{Configuration.class}, (proxy, method, arguments) -> directory.toString()));
      storage = new FileAccessKeyStorage();
    } else {
      JdbcDataSource h2 = new JdbcDataSource();
      h2.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
      storage = new JDBCAccessKeyStorage(h2);
      storage = new JDBCAccessKeyStorage(h2);
    }
    keys = new AccessKeys(storage, userStorage);
  }

  @AfterEach
  void forgetWiki() {
    Application.forceGet();
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void keysAreStored(String kind) {
    use(kind);
    assertEquals(List.of(), storage.loadAll("anna"));
    AccessKey key = new AccessKey("0a", "anna", "Käse = \"x\"\n#1", "hash", PROGRAM, true, TODAY, null, null);
    storage.create(key);
    storage.create(new AccessKey("0b", "ben", "", "hash", AGENT, false, TODAY, TODAY.plusDays(1), TODAY));
    assertEquals(List.of(key), storage.loadAll("anna"));
    assertEquals(TODAY.plusDays(1), storage.load("0b").expires());
    storage.setLastUsed("0a", TODAY);
    assertEquals(TODAY, storage.load("0a").lastUsed());
    assertEquals("Käse = \"x\"\n#1", storage.load("0a").name());
    storage.remove("0a");
    storage.setLastUsed("0a", TODAY);
    assertNull(storage.load("0a"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void aKeyIsOnlyGoodForWhatItWasMadeFor(String kind) {
    use(kind);
    String key = keys.create(users.get("anna"), " Laptop ", AGENT, false, 30);
    assertTrue(AccessKeys.isKey(key));
    assertEquals("anna", keys.authenticate(null, key, AGENT).getLogin());
    assertNotNull(keys.authenticate("anna", key, AGENT));
    assertNull(keys.authenticate("ben", key, AGENT));
    assertNull(keys.authenticate(null, key, PROGRAM));
    String wrong = key.substring(0, key.length() - 1) + (key.endsWith("0") ? "1" : "0");
    assertNull(keys.authenticate(null, wrong, AGENT));
    assertNull(keys.authenticate(null, "snip_../../x_y", AGENT));

    AccessKey stored = keys.getAll(users.get("anna")).get(0);
    assertEquals("Laptop", stored.name());
    assertEquals(TODAY, stored.lastUsed());
    assertFalse(key.contains(stored.hash()));
    assertFalse(stored.isExpired(TODAY.plusDays(30)));
    assertTrue(stored.isExpired(TODAY.plusDays(31)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void removedAndExpiredKeysAreRefused(String kind) {
    use(kind);
    String key = keys.create(users.get("anna"), "x", AGENT, true, 0);
    String id = keys.getAll(users.get("anna")).get(0).id();
    keys.remove(users.get("ben"), id);
    assertNotNull(keys.authenticate(null, key, AGENT));
    keys.remove(users.get("anna"), id);
    assertNull(keys.authenticate(null, key, AGENT));

    String old = keys.create(users.get("anna"), "x", AGENT, true, -1);
    assertNull(keys.authenticate(null, old, AGENT));
  }

  @Test
  void keysEndWithTheirUser() {
    use("h2");
    String key = keys.create(users.get("anna"), "x", AGENT, true, 0);
    new DefaultUserManager(userStorage, storage).remove(users.get("anna"));
    users.put("anna", new User("anna", "", ""));
    assertNull(keys.authenticate(null, key, AGENT));
  }

  @Test
  void aKeyForReadingChangesNothing() {
    use("h2");
    users.get("anna").setRoles(new Roles(Roles.ADMIN));
    User user = keys.authenticate(null, keys.create(users.get("anna"), "x", AGENT, false, 0), AGENT);
    for (Permission permission : Permission.values()) {
      assertEquals(permission == Permission.VIEW_RAW_SNIP, permission.isAllowed(user, null), permission.name());
    }
  }
}
