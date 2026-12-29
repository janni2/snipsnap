package org.snipsnap.net;

import java.io.IOException;
import java.time.LocalDate;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.security.Permission;
import org.snipsnap.snip.PageStatus;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.user.User;

/** Marks a page as checked or as outdated. */
public class SnipMarkServlet extends HttpServlet {
  private final SnipSpace space;
  private final Configuration config;

  public SnipMarkServlet(SnipSpace space, Configuration config) {
    this.config = config;
    this.space = space;
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    String name = request.getParameter("name");
    String status = request.getParameter("status");
    Snip snip = name == null ? null : space.load(name);
    if (snip == null) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }
    if (!"checked".equals(status) && !"outdated".equals(status) || !PageStatus.isPossible(snip)) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }
    User user = Application.get().getUser();
    if (Permission.EDIT_SNIP.isAllowed(user, snip)) {
      snip.setContent(PageStatus.mark(snip.getContent(), status.equals("outdated"), LocalDate.now(), user.getLogin()));
      space.store(snip);
    }
    response.sendRedirect(config.getUrl("/space/" + SnipLink.encode(name)));
  }
}
