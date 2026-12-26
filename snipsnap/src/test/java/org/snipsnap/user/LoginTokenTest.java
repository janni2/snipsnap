package org.snipsnap.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.user.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LoginTokenTest {
  private User user;

  @BeforeEach
  protected void setUp() {
    user = new User("Jörg:x", "secret", "");
    user.setApplication("app1");
  }

  @Test
  public void testValidToken() {
    String token = LoginToken.create(user, 1000);
    assertEquals("Jörg:x", LoginToken.getLogin(token, 999));
    assertTrue(LoginToken.isValid(token, user, 999));
  }

  @Test
  public void testExpiredToken() {
    assertFalse(LoginToken.isValid(LoginToken.create(user, 1000), user, 1001));
  }

  @Test
  public void testChangedTokenIsInvalid() {
    String token = LoginToken.create(user, 1000);
    assertFalse(LoginToken.isValid(token.replace(":1000:", ":9000:"), user, 999));
    assertFalse(LoginToken.isValid("", user, 999));
    assertFalse(LoginToken.isValid(null, user, 999));
    assertFalse(LoginToken.isValid(token, null, 999));
  }

  @Test
  public void testPasswordChangeInvalidatesToken() {
    String token = LoginToken.create(user, 1000);
    user.setPasswd("other");
    assertFalse(LoginToken.isValid(token, user, 999));
  }

  @Test
  public void testTokenOfOtherApplicationIsInvalid() {
    String token = LoginToken.create(user, 1000);
    user.setApplication("app2");
    assertFalse(LoginToken.isValid(token, user, 999));
  }
}
