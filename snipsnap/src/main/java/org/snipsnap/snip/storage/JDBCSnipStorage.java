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
import org.snipsnap.jdbc.SqlTimes;
import org.snipsnap.snip.Links;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipPostNameComparator;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.user.Permissions;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.SearchableSnipStorage;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Keeps snips in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCSnipStorage implements SearchableSnipStorage {
  private final static String SELECT =
    "SELECT name, content, cTime, mTime, cUser, mUser, parentSnip, commentSnip, permissions, " +
    "oUser, backLinks, snipLinks, labels, attachments, viewCount, version FROM Snip ";
  private final static String INSERT =
    "INSERT INTO Snip (content, cTime, mTime, cUser, mUser, parentSnip, commentSnip, permissions, " +
    "oUser, backLinks, snipLinks, labels, attachments, viewCount, version, name) " +
    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
  private final static String UPDATE =
    "UPDATE Snip SET content=?, cTime=?, mTime=?, cUser=?, mUser=?, parentSnip=?, commentSnip=?, permissions=?, " +
    "oUser=?, backLinks=?, snipLinks=?, labels=?, attachments=?, viewCount=?, version=? " +
    "WHERE name=?";

  // every database has its own order for characters like / and -, so names are always sorted and compared here
  private final static Comparator<Snip> BY_NAME = Comparator.comparing(Snip::getName);

  private final JdbcTemplate template;
  // a snip has to be the same object wherever it is used, changes would get lost otherwise
  private final Map<String, Snip> cache = new ConcurrentHashMap<>();

  public JDBCSnipStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public int storageCount() {
    return template.queryForObject("SELECT count(*) FROM Snip", Integer.class);
  }

  public List<Snip> storageAll() {
    List<Snip> snips = find("");
    snips.sort(BY_NAME);
    return snips;
  }

  public List<Snip> storageByHotness(int size) {
    return first(size, find("ORDER BY viewCount DESC"));
  }

  public List<Snip> storageByUser(String login) {
    List<Snip> snips = find("WHERE cUser=?", login);
    snips.sort(MemorySnipStorage.nameWithoutPathComparator);
    return snips;
  }

  public List<Snip> storageByDateSince(Instant date) {
    return find("WHERE mTime>=?", SqlTimes.of(date));
  }

  public List<Snip> storageByRecent(int size) {
    return first(size, find("ORDER BY mTime DESC"));
  }

  public List<Snip> storageByComments(Snip parent) {
    return find("WHERE commentSnip=? ORDER BY cTime", parent.getName());
  }

  public List<Snip> storageByParent(Snip parent) {
    return find("WHERE parentSnip=?", parent.getName());
  }

  public List<Snip> storageByDateInName(String nameSpace, String start, String end) {
    // start/2004-08-01/1
    List<Snip> posts = new ArrayList<>(List.of(match(nameSpace + "/" + start + "/", nameSpace + "/" + end + "/")));
    posts.sort(new SnipPostNameComparator());
    // old posts are only called 2004-08-01
    List<Snip> old = find("WHERE parentSnip=?", nameSpace);
    old.removeIf(snip -> snip.getName().compareTo(start) < 0 || snip.getName().compareTo(end) > 0);
    old.sort(BY_NAME.reversed());
    posts.addAll(old);
    return posts;
  }

  public Snip[] match(String pattern) {
    // wildcards in the pattern find too much, not every database can escape them
    String prefix = pattern.toUpperCase();
    List<Snip> snips = find("WHERE UPPER(name) LIKE UPPER(?)", pattern.replace('\\', '_') + "%");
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
    Snip snip = cache.get(name.toUpperCase());
    if (null == snip) {
      List<Snip> snips = find("WHERE UPPER(name)=UPPER(?)", name);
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
    Snip snip = SnipFactory.createNewSnip(name, content);
    template.update(INSERT, values(snip));
    return cached(snip);
  }

  public void storageRemove(Snip snip) {
    template.update("DELETE FROM Snip WHERE name=?", snip.getName());
    cache.remove(snip.getName().toUpperCase());
  }

  /** The values for INSERT and UPDATE. */
  private static Object[] values(Snip snip) {
    return new Object[]{
      snip.getContent(), SqlTimes.of(snip.getCTime()), SqlTimes.of(snip.getMTime()), snip.getCUser(), snip.getMUser(),
      snip.getParentName(), snip.getCommentedName(),
      snip.getPermissions().toString(), snip.getOUser(),
      snip.getBackLinks().toString(), snip.getSnipLinks().toString(),
      snip.getLabels().toString(), snip.getAttachments().toString(),
      snip.getViewCount(), snip.getVersion(), snip.getName()
    };
  }

  private List<Snip> find(String condition, Object... arguments) {
    return template.query(SELECT + condition, this::createSnip, arguments);
  }

  private static List<Snip> first(int count, List<Snip> snips) {
    return snips.size() > count ? snips.subList(0, count) : snips;
  }

  private Snip createSnip(ResultSet rs, int row) throws SQLException {
    String name = rs.getString("name");
    Snip known = cache.get(name.toUpperCase());
    if (null != known) {
      return known;
    }

    Snip snip = SnipFactory.createSnip(name, rs.getString("content"));
    snip.setCTime(SqlTimes.get(rs, "cTime"));
    snip.setMTime(SqlTimes.get(rs, "mTime"));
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
    Snip wrapped = (Snip) Aspects.wrap(snip);
    // another request may have loaded it at the same time
    Snip known = cache.putIfAbsent(snip.getName().toUpperCase(), wrapped);
    return null == known ? wrapped : known;
  }

  private static Snip[] array(List<Snip> snips) {
    return snips.toArray(new Snip[0]);
  }
}
