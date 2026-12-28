package org.snipsnap.net;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.user.User;
import org.snipsnap.security.AccessKey;
import org.snipsnap.security.AccessKeys;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Shows users their access keys, creates new ones and removes them. */
public class KeysServlet extends HttpServlet {
  /** What a key is for and whether it may write. */
  private static final Map<String, AccessKey.Purpose> USES = Map.of(
    "agent-read", AccessKey.Purpose.AGENT, "agent-write", AccessKey.Purpose.AGENT,
    "program-read", AccessKey.Purpose.PROGRAM, "program-write", AccessKey.Purpose.PROGRAM);
  private static final List<String> DAYS = List.of("30", "90", "365", "0");

  private final AccessKeys keys;

  public KeysServlet(AccessKeys keys) {
    this.keys = keys;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    User user = Application.get().getUser();
    if (isVisitor(user)) {
      Configuration config = Application.get().getConfiguration();
      request.setAttribute("referer", config.getUrl("/exec/keys"));
      request.getRequestDispatcher("/exec/login.jsp").forward(request, response);
      return;
    }
    request.setAttribute("keys", keys.getAll(user));
    request.setAttribute("days", DAYS);
    response.setHeader("Cache-Control", "no-store");
    request.getRequestDispatcher("/exec/keys.jsp").forward(request, response);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    User user = Application.get().getUser();
    if (isVisitor(user)) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
      return;
    }
    String remove = request.getParameter("remove");
    if (remove != null) {
      keys.remove(user, remove);
      response.sendRedirect(Application.get().getConfiguration().getUrl("/exec/keys"));
      return;
    }
    String name = request.getParameter("name");
    String use = request.getParameter("use");
    String days = request.getParameter("days");
    if (use == null || !USES.containsKey(use) || !DAYS.contains(days)) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }
    if (name == null || name.isBlank()) {
      request.setAttribute("error", "keys.error.name");
    } else {
      // the only time the key is shown
      request.setAttribute("created", keys.create(user, name, USES.get(use), use.endsWith("-write"), Integer.parseInt(days)));
    }
    doGet(request, response);
  }

  private static boolean isVisitor(User user) {
    return user == null || user.isGuest() || user.isNonUser();
  }
}
