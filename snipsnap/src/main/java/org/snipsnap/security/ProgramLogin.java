package org.snipsnap.security;

import org.snipsnap.api.user.User;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.BasicLogin;

/** Logs in programs, which send an access key or the password of the user with every request. */
public class ProgramLogin {
  private static final String BEARER = "Bearer ";

  private final AuthenticationService authentication;
  private final AccessKeys keys;

  public ProgramLogin(AuthenticationService authentication, AccessKeys keys) {
    this.authentication = authentication;
    this.keys = keys;
  }

  /**
   * @param header the header "Authorization", either with a key alone or with login and password
   * @return null if the login is missing or wrong
   */
  public User authenticate(String header, AccessKey.Purpose purpose) {
    if (header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
      return keys.authenticate(null, header.substring(BEARER.length()).strip(), purpose);
    }
    BasicLogin login = BasicLogin.of(header);
    return login == null ? null : authenticate(login.login(), login.password(), purpose);
  }

  /** Many programs only know passwords, so a key can stand in place of it. */
  private User authenticate(String login, String password, AccessKey.Purpose purpose) {
    return AccessKeys.isKey(password) ? keys.authenticate(login, password, purpose) : authentication.authenticate(login, password);
  }
}
