package org.snipsnap.test.security;

import junit.framework.TestCase;
import org.snipsnap.user.DefaultAuthenticationService;
import org.snipsnap.user.Digest;
import org.snipsnap.user.PasswordHash;
import org.snipsnap.user.PasswordService;
import snipsnap.api.storage.UserStorage;
import snipsnap.api.user.User;

import java.lang.reflect.Proxy;

public class PasswordTest extends TestCase {
  private static final String LEGACY = Digest.getDigest("secret");
  private User user = new User("Alice", "secret", "");
  private int stored = 0;

  private final UserStorage storage = (UserStorage) Proxy.newProxyInstance(getClass().getClassLoader(),
    new Class[]{UserStorage.class}, (proxy, method, args) -> {
      if ("storageStore".equals(method.getName())) {
        stored++;
      }
      return "storageLoad".equals(method.getName()) && "Alice".equals(args[0]) ? user : null;
    });

  public void testHashesAreSalted() {
    String hash = PasswordHash.create("secret");
    assertFalse(hash.equals(PasswordHash.create("secret")));
    assertTrue(PasswordHash.matches("secret", hash));
    assertFalse(PasswordHash.matches("Secret", hash));
    assertFalse(PasswordHash.matches(null, hash));
  }

  public void testLegacyHashIsReplacedOnLogin() {
    user.setPasswdHash(LEGACY);
    DefaultAuthenticationService service = new DefaultAuthenticationService(storage);
    assertNull(service.authenticate("Alice", "wrong"));
    assertEquals(LEGACY, user.getPasswd());
    assertNotNull(service.authenticate("Alice", "secret"));
    assertFalse(PasswordHash.needsUpgrade(user.getPasswd()));
    assertNotNull(service.authenticate("Alice", "secret"));
  }

  public void testHashIsNoPassword() {
    user.setPasswdHash(LEGACY);
    assertNull(new DefaultAuthenticationService(storage).authenticate("Alice", LEGACY));
  }

  public void testLongPasswordIsHashed() {
    String password = "a password with more than thirty characters";
    user.setPasswd(password);
    assertFalse(password.equals(user.getPasswd()));
    assertNotNull(new DefaultAuthenticationService(storage).authenticate("Alice", password));
  }

  public void testEmptyPasswordNeverMatches() {
    user.setPasswd("");
    assertNull(new DefaultAuthenticationService(storage).authenticate("Alice", ""));
    assertNull(new DefaultAuthenticationService(storage).authenticate("Alice", null));
    assertNull(new DefaultAuthenticationService(storage).authenticate(null, null));
  }

  public void testResetKeyWorksOnce() {
    PasswordService service = new PasswordService(storage);
    String old = service.getPassWordKey(user);
    String key = service.getPassWordKey(user);
    assertNull(service.changePassWord(old, "new"));
    assertNull(service.changePassWord("guess", "new"));
    assertEquals(user, service.changePassWord(key, "new"));
    assertTrue(PasswordHash.matches("new", user.getPasswd()));
    assertNull(service.changePassWord(key, "again"));
    assertEquals(1, stored);
  }
}
