package org.snipsnap.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.user.User;
import org.snipsnap.user.CurrentUsers;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.List;

/** Logs users in and out who have proved who they are with a form of SnipSnap. */
public class Logins {
  private final SecurityContextRepository sessions;
  private final RememberMe rememberMe;
  private final CurrentUsers currentUsers;

  public Logins(SecurityContextRepository sessions, RememberMe rememberMe, CurrentUsers currentUsers) {
    this.currentUsers = currentUsers;
    this.sessions = sessions;
    this.rememberMe = rememberMe;
  }

  public void login(HttpServletRequest request, HttpServletResponse response, User user) {
    currentUsers.enter(user, request.getSession());
    Authentication login = UsernamePasswordAuthenticationToken.authenticated(new LoggedIn(user), null, List.of());
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(login);
    SecurityContextHolder.setContext(context);
    sessions.saveContext(context, request, response);
    rememberMe.loginSuccess(request, response, login);
  }

  /** Forgets the login of the browser, the session has to be ended separately. */
  public void logout(HttpServletRequest request, HttpServletResponse response) {
    rememberMe.logout(request, response, null);
    SecurityContextHolder.clearContext();
  }
}
