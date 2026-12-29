package org.snipsnap.snip;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.user.User;
import org.snipsnap.user.UserManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class XMLSnipImportTest extends SnipTestSupport {
  private static final String USERS = "<snipspace>"
    + "<user><login>funzel</login><email>new@example.org</email></user>"
    + "<user><login>arte</login><passwd>secret</passwd><email>arte@example.org</email></user>"
    + "</snipspace>";

  private final Map<String, User> users = new HashMap<>();
  private XMLSnipImport snipImport;

  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
    users.put("funzel", new User("funzel", "funzel", "old@example.org"));
    UserManager manager = (UserManager) Proxy.newProxyInstance(getClass().getClassLoader(),
      new Class<?>[]{UserManager.class}, (proxy, method, args) -> switch (method.getName()) {
        case "exists" -> users.containsKey(args[0]);
        case "load" -> users.get(args[0]);
        case "create" -> new User((String) args[0], (String) args[1], (String) args[2]);
        case "systemStore" -> {
          users.put(((User) args[0]).getLogin(), (User) args[0]);
          yield null;
        }
        default -> throw new UnsupportedOperationException(method.getName());
      });
    snipImport = new XMLSnipImport(null, manager, null, null, null);
  }

  @Test
  public void testKnownUsersAreKept() throws IOException {
    load(USERS, XMLSnipImport.IMPORT_USERS);
    assertEquals("old@example.org", users.get("funzel").getEmail());
    assertEquals("arte@example.org", users.get("arte").getEmail());
  }

  @Test
  public void testKnownUsersAreOverwritten() throws IOException {
    load(USERS, XMLSnipImport.IMPORT_USERS | XMLSnipImport.OVERWRITE);
    assertEquals("new@example.org", users.get("funzel").getEmail());
  }

  @Test
  public void testUsersAreOnlyImportedIfWanted() throws IOException {
    load(USERS, XMLSnipImport.IMPORT_SNIPS);
    assertEquals(1, users.size());
  }

  @Test
  public void testBrokenDocumentIsRefused() {
    assertThrows(IOException.class, () -> load("<snipspace><user>", XMLSnipImport.IMPORT_USERS));
  }

  private void load(String xml, int flags) throws IOException {
    snipImport.load(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), flags);
  }
}
