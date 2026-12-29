package org.snipsnap.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.user.User;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.rememberme.TokenBasedRememberMeServices;

import java.net.URI;
import java.util.List;

/**
 * Keeps users logged in with a cookie. It is signed with the stored password hash of the user, so changing the password
 * invalidates all cookies and nothing has to be kept on the server.
 */
public class RememberMe extends TokenBasedRememberMeServices {
  private static final String COOKIE_NAME = "SnipSnapUser";
  private static final int SECONDS_VALID = 60 * 60 * 24 * 30;

  private final ObjectProvider<AuthenticationService> authentication;
  private final Configuration config;

  public RememberMe(ObjectProvider<UserManager> users, ObjectProvider<AuthenticationService> authentication, Configuration config) {
    super("SnipSnap", login -> load(users, login));
    this.config = config;
    this.authentication = authentication;
    setCookieName(COOKIE_NAME);
    setTokenValiditySeconds(SECONDS_VALID);
    setAlwaysRemember(true);
    setCookieCustomizer(cookie -> {
      cookie.setPath(getCookiePath());
      cookie.setAttribute("SameSite", "Lax");
    });
  }

  /** Without a password everybody could sign the cookie. */
  private static UserDetails load(ObjectProvider<UserManager> users, String login) {
    User user = users.getObject().load(login);
    if (user == null || user.getPasswd() == null || user.getPasswd().isEmpty()) {
      throw new UsernameNotFoundException("no user with a password");
    }
    return new LoggedIn(user);
  }

  /** Anybody can send a cookie that makes no sense, that is not an error of the server. */
  @Override
  public Authentication autoLogin(HttpServletRequest request, HttpServletResponse response) {
    try {
      return super.autoLogin(request, response);
    } catch (IllegalArgumentException e) {
      cancelCookie(request, response);
      return null;
    }
  }

  /** Whoever comes back within the time is not asked for the password again. */
  @Override
  protected UserDetails processAutoLoginCookie(String[] token, HttpServletRequest request, HttpServletResponse response) {
    User user = authentication.getObject().authenticate(super.processAutoLoginCookie(token, request, response).getUsername());
    if (user == null) {
      throw new UsernameNotFoundException("the user is gone");
    }
    LoggedIn login = new LoggedIn(user);
    onLoginSuccess(request, response, UsernamePasswordAuthenticationToken.authenticated(login, null, List.of()));
    return login;
  }

  @Override
  protected void cancelCookie(HttpServletRequest request, HttpServletResponse response) {
    if (extractRememberMeCookie(request) != null) {
      Cookie cookie = new Cookie(COOKIE_NAME, "");
      cookie.setPath(getCookiePath());
      cookie.setMaxAge(0);
      response.addCookie(cookie);
    }
  }

  /** Behind a proxy the path of the address may be another one than the server knows. */
  private String getCookiePath() {
    String path = URI.create(config.getUrl()).getPath();
    return path == null || path.isEmpty() ? "/" : path;
  }
}
