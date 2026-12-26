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

package org.snipsnap.snip.storage;

import org.snipsnap.interceptor.Aspects;
import org.snipsnap.snip.Links;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipPostNameComparator;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.user.Permissions;
import org.snipsnap.util.ApplicationAwareMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.CacheableStorage;
import org.snipsnap.api.storage.SnipStorage;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps snips in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCSnipStorage implements SnipStorage, CacheableStorage {
  private final static String SELECT =
    "SELECT applicationOid, name, content, cTime, mTime, cUser, mUser, parentSnip, commentSnip, permissions, " +
    "oUser, backLinks, snipLinks, labels, attachments, viewCount, version FROM Snip WHERE applicationOid=? ";
  private final static String INSERT =
    "INSERT INTO Snip (content, cTime, mTime, cUser, mUser, parentSnip, commentSnip, permissions, " +
    "oUser, backLinks, snipLinks, labels, attachments, viewCount, version, name, applicationOid) " +
    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
  private final static String UPDATE =
    "UPDATE Snip SET content=?, cTime=?, mTime=?, cUser=?, mUser=?, parentSnip=?, commentSnip=?, permissions=?, " +
    "oUser=?, backLinks=?, snipLinks=?, labels=?, attachments=?, viewCount=?, version=? " +
    "WHERE name=? AND applicationOid=?";

  // every database has its own order for characters like / and -, so names are always sorted and compared here
  private final static Comparator<Snip> BY_NAME = Comparator.comparing(Snip::getName);

  private final JdbcTemplate template;
  // a snip has to be the same object wherever it is used, changes would get lost otherwise
  private ApplicationAwareMap<? extends Map<String, Snip>> cache = new ApplicationAwareMap<>(ConcurrentHashMap<String, Snip>::new);

  public JDBCSnipStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public void setCache(ApplicationAwareMap<? extends Map<String, Snip>> cache) {
    this.cache = cache;
  }

  public int storageCount() {
    return template.queryForObject("SELECT count(*) FROM Snip WHERE applicationOid=?", Integer.class, application());
  }

  public List<Snip> storageAll() {
    return storageAll(application());
  }

  public List<Snip> storageAll(String applicationOid) {
    List<Snip> snips = find(Integer.MAX_VALUE, applicationOid, "");
    snips.sort(BY_NAME);
    return snips;
  }

  public List<Snip> storageByHotness(int size) {
    return find(size, application(), "ORDER BY viewCount DESC");
  }

  public List<Snip> storageByUser(String login) {
    List<Snip> snips = find("AND cUser=?", login);
    snips.sort(QuerySnipStorage.nameWithoutPathComparator);
    return snips;
  }

  public List<Snip> storageByDateSince(Timestamp date) {
    return find("AND mTime>=?", date);
  }

  public List<Snip> storageByRecent(String applicationOid, int size) {
    return find(size, applicationOid, "ORDER BY mTime DESC");
  }

  public List<Snip> storageByComments(Snip parent) {
    return find("AND commentSnip=? ORDER BY cTime", parent.getName());
  }

  public List<Snip> storageByParent(Snip parent) {
    return find("AND parentSnip=?", parent.getName());
  }

  public List<Snip> storageByParentNameOrder(Snip parent, int count) {
    List<Snip> snips = find("AND parentSnip=?", parent.getName());
    snips.sort(BY_NAME.reversed());
    return first(count, snips);
  }

  public List<Snip> storageByParentModifiedOrder(Snip parent, int count) {
    return find(count, application(), "AND parentSnip=? ORDER BY mTime DESC", parent.getName());
  }

  public List<Snip> storageByDateInName(String nameSpace, String start, String end) {
    // start/2004-08-01/1
    List<Snip> posts = new ArrayList<>(List.of(match(nameSpace + "/" + start + "/", nameSpace + "/" + end + "/")));
    posts.sort(new SnipPostNameComparator());
    // old posts are only called 2004-08-01
    List<Snip> old = find("AND parentSnip=?", nameSpace);
    old.removeIf(snip -> snip.getName().compareTo(start) < 0 || snip.getName().compareTo(end) > 0);
    old.sort(BY_NAME.reversed());
    posts.addAll(old);
    return posts;
  }

  public Snip[] match(String pattern) {
    // wildcards in the pattern find too much, not every database can escape them
    String prefix = pattern.toUpperCase();
    List<Snip> snips = find("AND UPPER(name) LIKE UPPER(?)", pattern.replace('\\', '_') + "%");
    snips.removeIf(snip -> !snip.getName().toUpperCase().startsWith(prefix));
    snips.sort(BY_NAME);
    return array(snips);
  }

  public Snip[] match(String start, String end) {
    String first = start.toUpperCase();
    String last = end.toUpperCase();
    int same = 0;
    while (same < start.length() && same < end.length() && start.charAt(same) == end.charAt(same)) {
      same++;
    }
    List<Snip> snips = new ArrayList<>(List.of(match(start.substring(0, same))));
    snips.removeIf(snip -> {
      String name = snip.getName().toUpperCase();
      return name.compareTo(first) < 0 || name.compareTo(last) > 0;
    });
    return array(snips);
  }

  public Snip storageLoad(String name) {
    Snip snip = cache.get().get(name.toUpperCase());
    if (null == snip) {
      List<Snip> snips = find("AND UPPER(name)=UPPER(?)", name);
      snip = snips.isEmpty() ? null : snips.get(0);
    }
    return snip;
  }

  public void storageStore(List<Snip> snips) {
    snips.forEach(this::storageStore);
  }

  public void storageStore(Snip snip) {
    template.update(UPDATE, values(snip));
  }

  public Snip storageCreate(String name, String content) {
    String login = Application.get().getUser().getLogin();
    Timestamp now = new Timestamp(System.currentTimeMillis());

    Snip snip = SnipFactory.createSnip(name, content);
    snip.setCTime(now);
    snip.setMTime(now);
    snip.setCUser(login);
    snip.setMUser(login);
    snip.setOUser(login);
    snip.setPermissions(new Permissions());
    snip.setBackLinks(new Links());
    snip.setSnipLinks(new Links());
    snip.setLabels(new Labels());
    snip.setAttachments(new Attachments());
    snip.setApplication(application());
    template.update(INSERT, values(snip));
    return cached(snip);
  }

  public void storageRemove(Snip snip) {
    template.update("DELETE FROM Snip WHERE name=? AND applicationOid=?", snip.getName(), snip.getApplication());
    cache.get(snip.getApplication()).remove(snip.getName().toUpperCase());
  }

  /** The values for INSERT and UPDATE. */
  private static Object[] values(Snip snip) {
    Snip parent = snip.getParent();
    Snip commented = snip.getCommentedSnip();
    return new Object[]{
      snip.getContent(), snip.getCTime(), snip.getMTime(), snip.getCUser(), snip.getMUser(),
      null == parent ? null : parent.getName(), null == commented ? null : commented.getName(),
      snip.getPermissions().toString(), snip.getOUser(),
      snip.getBackLinks().toString(), snip.getSnipLinks().toString(),
      snip.getLabels().toString(), snip.getAttachments().toString(),
      snip.getViewCount(), snip.getVersion(), snip.getName(), snip.getApplication()
    };
  }

  private List<Snip> find(String condition, Object... arguments) {
    return find(Integer.MAX_VALUE, application(), condition, arguments);
  }

  private List<Snip> find(int count, String applicationOid, String condition, Object... arguments) {
    Object[] all = new Object[arguments.length + 1];
    all[0] = applicationOid;
    System.arraycopy(arguments, 0, all, 1, arguments.length);
    List<Snip> snips = template.query(SELECT + condition, this::createSnip, all);
    return first(count, snips);
  }

  private static List<Snip> first(int count, List<Snip> snips) {
    return snips.size() > count ? snips.subList(0, count) : snips;
  }

  private Snip createSnip(ResultSet rs, int row) throws SQLException {
    String applicationOid = rs.getString("applicationOid");
    String name = rs.getString("name");
    Snip known = cache.get(applicationOid).get(name.toUpperCase());
    if (null != known) {
      return known;
    }

    Snip snip = SnipFactory.createSnip(name, rs.getString("content"));
    snip.setApplication(applicationOid);
    snip.setCTime(rs.getTimestamp("cTime"));
    snip.setMTime(rs.getTimestamp("mTime"));
    snip.setCUser(rs.getString("cUser"));
    snip.setMUser(rs.getString("mUser"));
    snip.setOUser(rs.getString("oUser"));
    snip.setCommentedName(rs.getString("commentSnip"));
    snip.setParentName(rs.getString("parentSnip"));
    snip.setPermissions(new Permissions(rs.getString("permissions")));
    snip.setBackLinks(new Links(rs.getString("backLinks")));
    snip.setSnipLinks(new Links(rs.getString("snipLinks")));
    snip.setLabels(new Labels(snip, rs.getString("labels")));
    snip.setAttachments(new Attachments(rs.getString("attachments")));
    snip.setViewCount(rs.getInt("viewCount"));
    snip.setVersion(rs.getInt("version"));
    return cached(snip);
  }

  private Snip cached(Snip snip) {
    Map<String, Snip> snips = cache.get(snip.getApplication());
    Snip wrapped = (Snip) Aspects.wrap(snip);
    // another request may have loaded it at the same time
    Snip known = snips.putIfAbsent(snip.getName().toUpperCase(), wrapped);
    return null == known ? wrapped : known;
  }

  private static String application() {
    return (String) Application.get().getObject(Application.OID);
  }

  private static Snip[] array(List<Snip> snips) {
    return snips.toArray(new Snip[0]);
  }
}
