package org.snipsnap.net;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.net.filter.ReadGuard;
import org.snipsnap.proposal.Proposals;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.UserManager;

import java.io.IOException;
import java.util.Map;

/**
 * Writes the pages of the wiki. What a page shows is in the directory <code>page</code> of the templates,
 * <code>frame.html</code> is around it.
 */
public class Pages {
  private final SnipSpace space;
  private final Templates templates;
  private final UserManager users;
  private final AttachmentStorage attachments;
  private final Configuration config;
  private final Proposals proposals;

  public Pages(SnipSpace space, Templates templates, UserManager users, AttachmentStorage attachments, Configuration config,
               Proposals proposals) {
    this.proposals = proposals;
    this.config = config;
    this.users = users;
    this.attachments = attachments;
    this.space = space;
    this.templates = templates;
  }

  /**
   * @param page name of the page, like "login"
   * @return false if there is no such page, then nothing is written
   */
  public boolean write(String page, HttpServletRequest request, HttpServletResponse response) throws IOException {
    if (!page.matches("[a-z]+") || !templates.exists("page/" + page)) {
      return false;
    }
    Application app = Application.get();
    templates.write("frame", "i18n.messages", Map.of("page", page, "app", app,
      "tools", new PageTools(space, users, attachments, app.getUser(), request.getHeader("Referer"), config, proposals),
      "mayRead", ReadGuard.mayRead(config, app.getUser())), request, response);
    return true;
  }
}
