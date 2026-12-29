package org.snipsnap.user;

import jakarta.servlet.http.HttpSession;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.user.User;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Knows whose session it is, to remember when somebody has left. */
public class CurrentUsers {
  private static final int SECONDS_FOR_GUESTS = 120;

  // sessions can end before the installation is finished, there are no users then
  private final ObjectProvider<UserManager> users;
  private final Map<HttpSession, User> sessions = new ConcurrentHashMap<>();

  public CurrentUsers(ObjectProvider<UserManager> users) {
    this.users = users;
  }

  /** The user of this request, who takes over the session. */
  public void enter(User user, HttpSession session) {
    Application app = Application.get();
    if (app.getUser() == user) {
      return;
    }
    if (app.getUser() != null) {
      leave(session);
    }
    app.setUser(user);
    sessions.put(session, user);
    if (isVisitor(user)) {
      session.setMaxInactiveInterval(SECONDS_FOR_GUESTS);
    }
  }

  public void leave(HttpSession session) {
    User user = sessions.remove(session);
    if (user != null && !isVisitor(user)) {
      users.getObject().loggedOut(user);
    }
  }

  private static boolean isVisitor(User user) {
    return user.isGuest() || user.isNonUser();
  }
}
