package org.snipsnap.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.user.User;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.context.DeferredSecurityContext;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.util.Objects;

/**
 * Remembers in the session who is logged in. An administrator may change or remove the user in the meantime, so they are
 * loaded again for each request. A new password ends all sessions that began with the old one.
 */
public class SessionUsers extends HttpSessionSecurityContextRepository {
  private static final Logger LOG = LoggerFactory.getLogger(SessionUsers.class);

  private final ObjectProvider<UserManager> users;

  public SessionUsers(ObjectProvider<UserManager> users) {
    this.users = users;
  }

  @Override
  public DeferredSecurityContext loadDeferredContext(HttpServletRequest request) {
    DeferredSecurityContext session = super.loadDeferredContext(request);
    return new DeferredSecurityContext() {
      private SecurityContext context;

      @Override
      public SecurityContext get() {
        if (context == null) {
          context = session.get();
          if (context.getAuthentication() != null && context.getAuthentication().getPrincipal() instanceof LoggedIn login
              && !refresh(login)) {
            LOG.info("ended a session, the user is gone or has a new password");
            request.getSession().removeAttribute(SPRING_SECURITY_CONTEXT_KEY);
            context = SecurityContextHolder.createEmptyContext();
          }
        }
        return context;
      }

      @Override
      public boolean isGenerated() {
        get();
        return session.isGenerated();
      }
    };
  }

  /** @return false if the login does not count anymore */
  boolean refresh(LoggedIn login) {
    User old = login.getUser();
    User current = users.getObject().load(old.getLogin());
    if (current == null || !Objects.equals(current.getPasswd(), old.getPasswd())) {
      return false;
    }
    current.setLastAccess(old.getLastAccess());
    current.setLastLogout(old.getLastLogout());
    login.setUser(current);
    return true;
  }
}
