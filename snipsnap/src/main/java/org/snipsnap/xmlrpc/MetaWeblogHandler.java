/**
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

package org.snipsnap.xmlrpc;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.net.FileUploadServlet;
import org.snipsnap.security.AccessController;
import org.snipsnap.snip.Blog;
import org.snipsnap.snip.BlogKit;
import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;
import org.snipsnap.user.AuthenticationService;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Vector;

/**
 * Handles XML-RPC calls for the MetaWeblog API
 * http://www.xmlrpc.com/metaWeblogApi
 * <p/>
 * A weblog is identified by the name of its snip and a post by the name of the post. The Blogger API
 * knows no titles, its "content" is the text of the post including the heading.
 * <p/>
 * Some design ideas taken from Blojsom, thanks.
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class MetaWeblogHandler extends XmlRpcSupport implements MetaWeblogAPI {
  public static final String API_PREFIX = "metaWeblog";

  private final AccessController accessController;
  private final AttachmentStorage attachmentStorage;
  private final SnipSpace space;

  public MetaWeblogHandler(AuthenticationService authenticationService, AccessController accessController,
                           AttachmentStorage attachmentStorage, SnipSpace space) {
    this.authenticationService = authenticationService;
    this.accessController = accessController;
    this.attachmentStorage = attachmentStorage;
    this.space = space;
  }

  public String getName() {
    return API_PREFIX;
  }

  ///
  /// Blogger API methods
  ///

  public String newPost(String appkey, String blogid, String username, String password,
                        String body, boolean publish) throws Exception {
    authenticate(username, password);
    return getBlog(blogid).post(body).getName();
  }

  public boolean editPost(String appkey, String postId, String username, String password,
                          String body, boolean publish) throws Exception {
    authenticate(username, password);
    return store(load(postId), body);
  }

  public Vector<Object> getUsersBlogs(String appkey, String username, String password) throws Exception {
    authenticate(username, password);
    Snip start = space.getBlog().getSnip();
    return new Vector<>(List.of(new Hashtable<>(Map.of(
        "url", getUrl(start),
        "blogid", start.getName(),
        "blogName", Application.get().getConfiguration().getName()))));
  }

  public Hashtable<String, Object> getPost(String appkey, String postId, String username,
                                           String password) throws Exception {
    return getPost(postId, username, password);
  }

  public boolean deletePost(String appkey, String postId, String username, String password,
                            boolean publish) throws Exception {
    authenticate(username, password);
    space.remove(load(postId));
    return true;
  }

  public Vector<Object> getRecentPosts(String appkey, String blogid, String username, String password,
                                       int numberOfPosts) throws Exception {
    return getRecentPosts(blogid, username, password, numberOfPosts);
  }

  ///
  /// MetaWeblog API methods
  ///

  public String newPost(String blogid, String username, String password,
                        Hashtable<String, Object> post, boolean publish) throws Exception {
    authenticate(username, password);
    return getBlog(blogid).post(getText(post, "")).getName();
  }

  public Hashtable<String, Object> getPost(String postId, String username, String password) throws XmlRpcException {
    authenticate(username, password);
    return describe(load(postId));
  }

  public boolean editPost(String postId, String username, String password,
                          Hashtable<String, Object> post, boolean publish) throws Exception {
    authenticate(username, password);
    Snip snip = load(postId);
    return store(snip, getText(post, BlogKit.getTitle(snip.getContent())));
  }

  public Vector<Object> getRecentPosts(String blogid, String username, String password,
                                       int numberOfPosts) throws Exception {
    authenticate(username, password);
    Vector<Object> posts = new Vector<>();
    for (Snip snip : getBlog(blogid).getPosts(Math.max(0, numberOfPosts))) {
      posts.add(describe(snip));
    }
    return posts;
  }

  /**
   * Stores a file at the page of the weblog, or at a post if there is a "postid". That and the
   * type as "key" are not part of the specification, older versions of SnipSnap needed them.
   */
  public Hashtable<String, Object> newMediaObject(String blogid, String username, String password,
                                                  Hashtable<String, Object> file) throws Exception {
    authenticate(username, password);
    String postId = (String) file.get("postid");
    Snip snip = postId == null || postId.isEmpty() ? getBlog(blogid).getSnip() : load(postId);
    if (!accessController.checkPermission(Application.get().getUser(), AccessController.ADD_ATTACHMENT, snip)) {
      throw new XmlRpcException(0, "Do not have write access to this snip");
    }

    String type = (String) file.getOrDefault("type", file.getOrDefault("key", "application/octet-stream"));
    if (!(file.get("name") instanceof String name) || !(file.get("bits") instanceof byte[] data)) {
      throw new XmlRpcException(0, "name or bits of the file are missing");
    }
    // some programs keep files with the same name apart by folders, there are none for attachments
    name = name.replaceAll("[/\\\\]+", "-").replaceAll("^[.-]+", "");
    if (name.isEmpty()) {
      throw new XmlRpcException(0, "name of the file is missing");
    }
    try {
      Attachment attachment = FileUploadServlet.attach(snip, name, type, new ByteArrayInputStream(data), attachmentStorage);
      space.store(snip);
      return new Hashtable<>(Map.of("url", getUrl(snip) + "/" + attachment.getNameEncoded()));
    } catch (IOException e) {
      throw new XmlRpcException(0, "Error writing file to disk: " + e.getMessage());
    }
  }

  /** "0" was the id of the only weblog in older versions. */
  private Blog getBlog(String blogid) throws XmlRpcException {
    if (blogid.isEmpty() || "0".equals(blogid)) {
      return space.getBlog();
    }
    load(blogid);
    return space.getBlog(blogid);
  }

  private Snip load(String name) throws XmlRpcException {
    Snip snip = space.load(name);
    if (snip == null) {
      throw new XmlRpcException(0, "there is no " + name);
    }
    return snip;
  }

  private boolean store(Snip snip, String content) {
    snip.setContent(content);
    space.store(snip);
    return true;
  }

  private static String getText(Hashtable<String, Object> post, String defaultTitle) {
    String title = (String) post.getOrDefault("title", defaultTitle);
    String text = (String) post.getOrDefault("description", "");
    return title.isBlank() ? text : BlogKit.getContent(title.trim(), text);
  }

  private static Hashtable<String, Object> describe(Snip snip) {
    String content = snip.getContent();
    String user = snip.getOUser() == null ? snip.getCUser() : snip.getOUser();
    Hashtable<String, Object> post = new Hashtable<>();
    post.put("postid", snip.getName());
    post.put("userid", user == null ? "" : user);
    post.put("title", BlogKit.getTitle(content));
    post.put("description", BlogKit.getText(content));
    post.put("content", content);
    post.put("link", getUrl(snip));
    post.put("permaLink", getUrl(snip));
    post.put("guid", getUrl(snip));
    post.put("comments", Application.get().getConfiguration().getUrl("/comments/" + SnipLink.encode(snip.getName()) + "#post"));
    post.put("dateCreated", snip.getCTime());
    post.put("pubDate", snip.getCTime());
    return post;
  }

  private static String getUrl(Snip snip) {
    return Application.get().getConfiguration().getUrl("/space/" + SnipLink.encode(snip.getName()));
  }
}
