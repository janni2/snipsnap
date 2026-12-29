package org.snipsnap.net;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.snip.Modified;
import org.snipsnap.snip.PageStatus;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.render.links.BackLinks;
import org.snipsnap.render.links.SnipLinks;
import org.snipsnap.proposal.Proposal;
import org.snipsnap.proposal.Proposals;
import org.snipsnap.security.Permission;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.UserManager;
import org.snipsnap.util.Encoder;
import org.snipsnap.util.ResourceManager;

import java.io.IOException;
import java.io.StringWriter;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.text.MessageFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * What templates can call as <code>tools</code>. Methods that return HTML are for <code>th:utext</code>.
 */
public class PageTools {
  private final SnipSpace space;
  private final UserManager users;
  private final AttachmentStorage attachments;
  private final User user;
  private final String referer;
  private final Configuration config;
  private final Proposals proposals;

  PageTools(SnipSpace space, UserManager users, AttachmentStorage attachments, User user, String referer, Configuration config,
            Proposals proposals) {
    this.proposals = proposals;
    this.config = config;
    this.space = space;
    this.users = users;
    this.attachments = attachments;
    this.user = user;
    this.referer = referer;
  }

  /** The address the user came from. */
  public String getReferer() {
    return referer == null ? "" : referer;
  }

  public Locale getLocale() {
    return ResourceManager.getLocale("i18n.messages");
  }

  /** @param permission name of a {@link Permission} */
  public boolean may(String permission, Snip snip) {
    return Permission.valueOf(permission).isAllowed(user, snip);
  }

  public String date(Instant date) {
    return date == null ? "" : DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT)
      .withLocale(getLocale()).withZone(ZoneId.systemDefault()).format(date);
  }

  /** HTML that says who wrote the page and who changed it last. */
  public String modified(Snip snip) {
    return message("modified.info", userLink(snip.getCUser()), userLink(snip.getMUser()), Modified.getNiceTime(snip.getMTime()));
  }

  /** HTML that only says who changed it last. */
  public String modifiedShort(Snip snip) {
    return message("modified.info.short", userLink(snip.getCUser()), Modified.getNiceTime(snip.getMTime()));
  }

  private static String message(String key, Object... values) {
    return new MessageFormat(ResourceManager.getString("i18n.messages", key), ResourceManager.getLocale("i18n.messages")).format(values);
  }

  /** Removed users have no page anymore. */
  private String userLink(String login) {
    return users.exists(login) ? SnipLink.createLink(login) : Encoder.escape(String.valueOf(login));
  }

  /** HTML of links to the files of a page. */
  public String attachments(Snip snip) {
    return snip.getAttachments().getLinks(snip.getName(), attachments);
  }

  /** What is said about the page, or null. */
  public PageStatus status(Snip snip) {
    return PageStatus.of(snip).orElse(null);
  }

  public boolean mayMark(Snip snip) {
    return PageStatus.isPossible(snip) && Permission.EDIT_SNIP.isAllowed(user, snip);
  }

  /** What AI agents have proposed and nobody has decided, nothing for guests. */
  public List<Proposal> getProposals() {
    return user == null || user.isGuest() || user.isNonUser() ? List.of() : proposals.getAll();
  }

  public List<Proposal> proposals(Snip snip) {
    return getProposals().stream().filter(proposal -> proposal.page().equalsIgnoreCase(snip.getName())).toList();
  }

  /** The pages for the column at the side. */
  public List<Snip> getPortlets() {
    List<Snip> portlets = new ArrayList<>();
    for (int i = 1; ; i++) {
      Snip snip = load("snipsnap-portlet-" + i);
      if (snip == null) {
        snip = load("SnipSnap/portlet/" + i);
      }
      if (snip == null) {
        return portlets;
      }
      portlets.add(snip);
    }
  }

  private Snip load(String name) {
    return space.exists(name) ? space.load(name) : null;
  }

  /** HTML of a page, nothing if it does not exist. */
  public String content(String name) {
    Snip snip = load(name);
    return snip == null ? "" : snip.getXMLContent();
  }

  /** HTML of an image of the theme. */
  public String image(String name) throws IOException {
    return SnipLink.appendImage(new StringWriter(), name, null).toString();
  }

  /** HTML of the logo, which is attached to the configuration. */
  public String logo() throws IOException {
    return SnipLink.appendImageWithRoot(new StringWriter(), SnipLink.getSpaceRoot() + "/SnipSnap/config",
      config.getLogo(), config.getName(), null, null).toString();
  }

  /** HTML of links to the pages above. */
  public String path(Snip snip) throws IOException {
    StringWriter writer = new StringWriter();
    snip.getPath().append(writer, space);
    return writer.toString();
  }

  /** The page and those above it, like "a", "a/b" and "a/b/c". */
  public List<String> paths(String name) {
    List<String> paths = new ArrayList<>();
    for (int end = name.indexOf('/'); end >= 0; end = name.indexOf('/', end + 1)) {
      paths.add(name.substring(0, end));
    }
    if (!name.isEmpty()) {
      paths.add(name);
    }
    return paths;
  }

  /** HTML of a link to an old version. */
  public String versionLink(Snip snip, int version) {
    return "<a href=\"exec/version?name=" + Encoder.escapeAttribute(snip.getNameEncoded()) + "&amp;version=" + version + "\">#" + version + "</a>";
  }

  /** HTML of links to where readers went from here. */
  public String snipLinks(Snip snip) {
    StringWriter writer = new StringWriter();
    SnipLinks.appendTo(writer, snip.getAccess().getSnipLinks(), 4, "#ffffff", "#b0b0b0");
    return writer.toString();
  }

  /** HTML of links to where readers came from. */
  public String backLinks(Snip snip) {
    StringWriter writer = new StringWriter();
    BackLinks.appendTo(writer, snip.getAccess().getBackLinks(), 15);
    return writer.toString();
  }
}
