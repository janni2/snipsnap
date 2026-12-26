package org.snipsnap.test.security;

import junit.framework.TestCase;
import org.snipsnap.user.LoginToken;
import snipsnap.api.user.User;

public class LoginTokenTest extends TestCase {
  private User user;

  protected void setUp() {
    user = new User("Jörg:x", "secret", "");
    user.setApplication("app1");
  }

  public void testValidToken() {
    String token = LoginToken.create(user, 1000);
    assertEquals("Jörg:x", LoginToken.getLogin(token, 999));
    assertTrue(LoginToken.isValid(token, user, 999));
  }

  public void testExpiredToken() {
    assertFalse(LoginToken.isValid(LoginToken.create(user, 1000), user, 1001));
  }

  public void testChangedTokenIsInvalid() {
    String token = LoginToken.create(user, 1000);
    assertFalse(LoginToken.isValid(token.replace(":1000:", ":9000:"), user, 999));
    assertFalse(LoginToken.isValid("", user, 999));
    assertFalse(LoginToken.isValid(null, user, 999));
    assertFalse(LoginToken.isValid(token, null, 999));
  }

  public void testPasswordChangeInvalidatesToken() {
    String token = LoginToken.create(user, 1000);
    user.setPasswd("other");
    assertFalse(LoginToken.isValid(token, user, 999));
  }

  public void testTokenOfOtherApplicationIsInvalid() {
    String token = LoginToken.create(user, 1000);
    user.setApplication("app2");
    assertFalse(LoginToken.isValid(token, user, 999));
  }
}
