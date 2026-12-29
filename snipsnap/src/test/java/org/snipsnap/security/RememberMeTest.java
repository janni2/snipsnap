package org.snipsnap.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.user.User;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.web.authentication.rememberme.InvalidCookieException;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RememberMeTest {
  private final Map<String, User> users = new HashMap<>();
  private final Signer rememberMe = new Signer(provider(UserManager.class), provider(AuthenticationService.class));
  private final SessionUsers sessions = new SessionUsers(provider(UserManager.class));
  private final long later = System.currentTimeMillis() + 60000;

  private static class Signer extends RememberMe {
    Signer(ObjectProvider<UserManager> users, ObjectProvider<AuthenticationService> authentication) {
      super(users, authentication, null);
    }

    String sign(long expires, String login, String hash) {
      return makeTokenSignature(expires, login, hash);
    }
  }

  /** Both services only have to find users here. */
  private <T> ObjectProvider<T> provider(Class<T> type) {
    Object service = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
      (proxy, method, arguments) -> users.get(arguments[0]));
    return new StaticListableBeanFactory(Map.of("service", service)).getBeanProvider(type);
  }

  @BeforeEach
  public void createUser() {
    users.put("anna", new User("anna", "secret", ""));
  }

  private String[] token(String login, long expires, String hash) {
    return new String[]{login, Long.toString(expires), "SHA256", rememberMe.sign(expires, login, hash)};
  }

  private void refused(String... token) {
    assertThrows(RuntimeException.class, () -> rememberMe.processAutoLoginCookie(token, null, null));
  }

  @Test
  public void signatureDependsOnUserAndTime() {
    String hash = users.get("anna").getPasswd();
    String[] token = token("anna", later, hash);
    token[1] = Long.toString(later + 1);
    assertThrows(InvalidCookieException.class, () -> rememberMe.processAutoLoginCookie(token, null, null));
    refused(token("ben", later, hash));
    refused(token("anna", System.currentTimeMillis() - 1, hash));
    refused("anna", Long.toString(later), "SHA256", "");
  }

  @Test
  public void newPasswordEndsTheLogin() {
    String hash = users.get("anna").getPasswd();
    User old = new User("anna", "", "");
    old.setPasswdHash(hash);
    LoggedIn login = new LoggedIn(old);
    assertTrue(sessions.refresh(login));
    users.put("anna", new User("anna", "other", ""));
    refused(token("anna", later, hash));
    assertFalse(sessions.refresh(login));
  }

  @Test
  public void usersWithoutPasswordHaveNoCookie() {
    User user = new User("carl", "", "");
    users.put("carl", user);
    refused(token("carl", later, user.getPasswd()));
    refused(token("carl", later, ""));
  }

  @Test
  public void changesOfTheUserCountAtOnce() {
    LoggedIn login = new LoggedIn(new User("anna", "", ""));
    User changed = new User("anna", "", "anna@example.org");
    users.put("anna", changed);
    assertTrue(sessions.refresh(login));
    assertEquals("anna@example.org", login.getUser().getEmail());
    users.remove("anna");
    assertFalse(sessions.refresh(login));
  }
}
