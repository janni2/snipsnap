package org.snipsnap.net;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.proposal.Proposal;
import org.snipsnap.proposal.Proposals;
import org.snipsnap.snip.SnipFormatter;
import org.snipsnap.versioning.LineDiff;

import java.io.IOException;

/** Shows what AI agents have proposed. A person accepts or refuses it. */
public class ProposalsServlet extends HttpServlet {
  private final Proposals proposals;
  private final SnipSpace space;
  private final Configuration config;
  private final Pages pages;

  public ProposalsServlet(Proposals proposals, SnipSpace space, Configuration config, Pages pages) {
    this.proposals = proposals;
    this.space = space;
    this.config = config;
    this.pages = pages;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    User user = Application.get().getUser();
    String id = request.getParameter("id");
    if (isVisitor(user)) {
      request.setAttribute("referer", config.getUrl("/exec/proposals"));
      pages.write("login", request, response);
      return;
    }
    if (id == null) {
      request.setAttribute("proposals", proposals.getAll());
      pages.write("proposals", request, response);
      return;
    }
    Proposal proposal = proposals.get(id).orElse(null);
    if (proposal == null) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }
    Snip snip = space.load(proposal.page());
    String text = Proposals.textOf(proposal, user);
    request.setAttribute("proposal", proposal);
    request.setAttribute("current", proposals.isCurrent(proposal));
    request.setAttribute("mayDecide", proposals.mayDecide(proposal, user));
    request.setAttribute("preview", SnipFormatter.toXML(snip, text));
    if (snip != null) {
      request.setAttribute("diff", LineDiff.compare(snip.getContent(), text));
    }
    pages.write("proposal", request, response);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    User user = Application.get().getUser();
    String id = request.getParameter("id");
    String decision = request.getParameter("decision");
    if (isVisitor(user)) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
      return;
    }
    Proposal proposal = proposals.get(id).orElse(null);
    if (proposal == null) {
      response.sendError(HttpServletResponse.SC_NOT_FOUND);
    } else if (!"accept".equals(decision) && !"refuse".equals(decision)) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST);
    } else if (!proposals.mayDecide(proposal, user)) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
    } else if (decision.equals("refuse")) {
      proposals.remove(proposal);
      response.sendRedirect(config.getUrl("/exec/proposals"));
    } else {
      // the page of the proposal tells why it was not possible
      response.sendRedirect(config.getUrl(proposals.accept(proposal, user) ? "/space/" + SnipLink.encode(proposal.page())
        : "/exec/proposals?id=" + proposal.id()));
    }
  }

  private static boolean isVisitor(User user) {
    return user == null || user.isGuest() || user.isNonUser();
  }
}
