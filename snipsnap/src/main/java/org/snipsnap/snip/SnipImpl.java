/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
package org.snipsnap.snip;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.security.acl.Principal;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.api.label.Labels;
import org.snipsnap.snip.name.NameFormatter;
import org.snipsnap.snip.name.PathRemoveFormatter;
import org.snipsnap.snip.name.WeblogNameFormatter;
import org.snipsnap.user.Permissions;

import java.io.IOException;
import java.io.Writer;
import java.sql.Timestamp;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpaceFactory;

/**
 * Central class for snips.
 * <p/>
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class SnipImpl implements Snip {
  private static final Logger LOG = LoggerFactory.getLogger(SnipImpl.class);
  private static final NameFormatter TITLE = titleFormatter();

  private Snip proxy;
  private String content;

  private String applicationOid;

  private Comments comments;
  private String name;
  private String oUser;

  private Permissions permissions;
  private Access access;
  private Labels labels;
  private Attachments attachments;
  private Modified modified;
  private int version = 1;

  private String commentedName;
  private String parentName;

  public void setProxy(Snip proxy) {
    this.proxy = proxy;
  }

  public SnipImpl(String name, String content) {
    this.name = name;
    this.modified = new Modified();
    this.access = new Access();
    this.content = content;
  }

  public int getVersion() {
    return this.version;
  }

  public void setVersion(int version) {
    this.version = version;
  }

  public void setApplication(String applicationOid) {
    this.applicationOid = applicationOid;
  }

  public String getApplication() {
    return applicationOid;
  }

  public Access getAccess() {
    return access;
  }

  public Modified getModified() {
    return modified;
  }

  /**
   * Returns true, when the snip is a weblog.
   * Currently only test against 'start'.
   * Should be extendet to test a "weblog"-label
   *
   * @return true, if the snip is a weblog
   */
  public boolean isWeblog() {
    return getContent().indexOf("{weblog") != -1;
  }

  public Principal getOwner() {
    return new Principal(getCUser());
  }

  public void addPermission(String permission, String role) {
    permissions.add(permission, role);
  }

  public void setPermissions(Permissions permissions) {
    this.permissions = permissions;
  }

  public Permissions getPermissions() {
    return permissions;
  }

  public String getOUser() {
    return oUser;
  }

  public void setOUser(String oUser) {
    this.oUser = oUser;
  }

  public Attachments getAttachments() {
    return attachments;
  }

  public void setAttachments(Attachments attachments) {
    this.attachments = attachments;
  }

  public Labels getLabels() {
    return labels;
  }

  public void setLabels(Labels labels) {
    this.labels = labels;
  }

  public Links getBackLinks() {
    return access.getBackLinks();
  }

  public Links getSnipLinks() {
    return access.getSnipLinks();
  }

  public void setBackLinks(Links backLinks) {
    access.setBackLinks(backLinks);
  }

  public void setSnipLinks(Links snipLinks) {
    access.setSnipLinks(snipLinks);
  }

  public int getViewCount() {
    return access.getViewCount();
  }

  public void setViewCount(int count) {
    access.setViewCount(count);
  }

  public Timestamp getCTime() {
    return modified.getcTime();
  }

  public void setCTime(Timestamp cTime) {
    this.modified.setcTime(cTime);
  }

  public Timestamp getMTime() {
    return modified.getmTime();
  }

  public void setMTime(Timestamp mTime) {
    this.modified.setmTime(mTime);
  }

  public String getCUser() {
    return modified.getcUser();
  }

  public void setCUser(String cUser) {
    this.modified.setcUser(cUser);
  }

  public String getMUser() {
    return modified.getmUser();
  }

  public void setMUser(String mUser) {
    this.modified.setmUser(mUser);
  }

  public Snip getCommentedSnip() {
    return load(commentedName);
  }

  public boolean isComment() {
    return null != getCommentedSnip();
  }

  public Comments getComments() {
    if (null == comments) {
      comments = new Comments(proxy);
    }
    return comments;
  }

  public Snip getParent() {
    return load(parentName);
  }

  private static Snip load(String name) {
    return null == name || name.isEmpty() ? null : SnipSpaceFactory.getInstance().load(name);
  }

  public void setParentName(String name) {
    this.parentName = name;
  }

  public String getParentName() {
    return parentName;
  }

  public void setCommentedName(String name) {
    this.commentedName = name;
  }

  public String getCommentedName() {
    return commentedName;
  }

  public String getName() {
    return name;
  }

  /**
   * Return an encoded version of the name,
   * especially spaces replaced with "+"
   *
   * @return encoded name of snip
   */
  public String getNameEncoded() {
    try {
      return SnipLink.encode(getName());
    } catch (Exception e) {
      return getName();
    }
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public String getLink() {
    return SnipLink.createLink(this.name);
  }

  public String getAttachmentString() {
    // THIS IS FILE DEPENDENT!
    // ABSTRACT TO ATTACHMENT STORAGE      \
    return attachments.getLinks(name);
  }

  public String toXML() {
    return SnipFormatter.toXML(null == proxy ? this : proxy, getContent());
  }

  // ERRORS SHOULD NOT BE HANDLED IN SNIP
  public String getXMLContent() {
    String tmp = null;
    try {
      tmp = toXML();
    } catch (Exception e) {
      tmp = "<span class=\"error\">" + e + "</span>";
      LOG.error("unable to render {}", getName(), e);
    } catch (Error err) {
      LOG.error("unable to render {}", getName(), err);
      tmp = "<span class=\"error\">" + err + "</span>";
    }

    return tmp;
  }

  public Writer appendTo(Writer s) throws IOException {
    s.write(getXMLContent());
    return s;
  }

  public SnipPath getPath() {
    return new SnipPath(this);
  }

  public String getTitle() {
    return TITLE.format(name);
  }

  private static NameFormatter titleFormatter() {
    PathRemoveFormatter formatter = new PathRemoveFormatter();
    formatter.setParent(new WeblogNameFormatter());
    return formatter;
  }

  public int hashCode() {
    return name.hashCode();
  }

  public boolean equals(Object obj) {
    if (!(obj instanceof Snip)) {
      return false;
    }

    return ((Snip) obj).getName().equals((this.name));
  }

  public String toString() {
    return getName();
  }
}
