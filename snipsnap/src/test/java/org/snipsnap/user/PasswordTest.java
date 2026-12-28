package org.snipsnap.user;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PasswordTest {
  private static final String LEGACY = Digest.getDigest("secret");
  private User user = new User("Alice", "secret", "");
  private int stored = 0;

  private final UserStorage storage = (UserStorage) Proxy.newProxyInstance(getClass().getClassLoader(),
    new Class<?>[]{UserStorage.class}, (proxy, method, args) -> {
      if ("storageStore".equals(method.getName())) {
        stored++;
      }
      return "storageLoad".equals(method.getName()) && "Alice".equals(args[0]) ? user : null;
    });

  @Test
  public void testHashesAreSalted() {
    String hash = PasswordHash.create("secret");
    assertFalse(hash.equals(PasswordHash.create("secret")));
    assertTrue(PasswordHash.matches("secret", hash));
    assertFalse(PasswordHash.matches("Secret", hash));
    assertFalse(PasswordHash.matches(null, hash));
  }

  @Test
  public void testLegacyHashIsReplacedOnLogin() {
    user.setPasswdHash(LEGACY);
    DefaultAuthenticationService service = new DefaultAuthenticationService(storage, new LoginThrottle());
    assertNull(service.authenticate("Alice", "wrong"));
    assertEquals(LEGACY, user.getPasswd());
    assertNotNull(service.authenticate("Alice", "secret"));
    assertFalse(PasswordHash.needsUpgrade(user.getPasswd()));
    assertNotNull(service.authenticate("Alice", "secret"));
  }

  @Test
  public void testHashIsNoPassword() {
    user.setPasswdHash(LEGACY);
    assertNull(new DefaultAuthenticationService(storage, new LoginThrottle()).authenticate("Alice", LEGACY));
  }

  @Test
  public void testLongPasswordIsHashed() {
    String password = "a password with more than thirty characters";
    user.setPasswd(password);
    assertFalse(password.equals(user.getPasswd()));
    assertNotNull(new DefaultAuthenticationService(storage, new LoginThrottle()).authenticate("Alice", password));
  }

  @Test
  public void testEmptyPasswordNeverMatches() {
    user.setPasswd("");
    assertNull(new DefaultAuthenticationService(storage, new LoginThrottle()).authenticate("Alice", ""));
    assertNull(new DefaultAuthenticationService(storage, new LoginThrottle()).authenticate("Alice", null));
    assertNull(new DefaultAuthenticationService(storage, new LoginThrottle()).authenticate(null, null));
  }

  @Test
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

  @Test
  public void testKeyOfARemovedUserIsWorthless() {
    PasswordService service = new PasswordService(storage);
    assertNull(service.changePassWord(service.getPassWordKey(new User("Bob", "secret", "")), "new"));
    assertEquals(0, stored);
  }

  @Test
  public void testEndOfASessionKeepsChanges() {
    User session = new User("Alice", "old", "");
    session.setRoles(new Roles("Admin"));
    session.lastAccess();
    new DefaultUserManager(storage, null).loggedOut(session);
    assertEquals(1, stored);
    assertTrue(PasswordHash.matches("secret", user.getPasswd()));
    assertFalse(user.getRoles().contains("Admin"));
    assertEquals(session.getLastAccess(), user.getLastLogout());
  }

  @Test
  public void testEndOfASessionDoesNotBringBackARemovedUser() {
    new DefaultUserManager(storage, null).loggedOut(new User("Bob", "secret", ""));
    assertEquals(0, stored);
  }

  @Test
  public void testGuessingIsRefused() {
    DefaultAuthenticationService service = new DefaultAuthenticationService(storage, new LoginThrottle());
    for (int i = 0; i < LoginThrottle.LIMIT; i++) {
      assertFalse(service.isBlocked("Alice"));
      assertNull(service.authenticate("Alice", "guess" + i));
    }
    assertTrue(service.isBlocked("Alice"));
    assertNull(service.authenticate("Alice", "secret"), "right password");
  }
}
