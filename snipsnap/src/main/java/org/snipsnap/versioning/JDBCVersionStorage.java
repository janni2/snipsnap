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

package org.snipsnap.versioning;

import org.snipsnap.snip.SnipImpl;
import org.springframework.jdbc.core.JdbcTemplate;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.storage.VersionStorage;

import javax.sql.DataSource;
import java.util.List;

/**
 * Keeps old versions of snips in a database.
 *
 * @author Stephan J. Schmidt
 */
public class JDBCVersionStorage implements VersionStorage {
  private final JdbcTemplate template;

  public JDBCVersionStorage(DataSource dataSource) {
    template = new JdbcTemplate(dataSource);
  }

  public Snip loadVersion(Snip snip, int version) {
    List<Snip> snips = template.query(
      "SELECT version, content, mTime, mUser, labels, viewCount FROM SnipVersion " +
      "WHERE name=? AND applicationOid=? AND version=?", (rs, row) -> {
        Snip old = new SnipImpl(snip.getName(), "");
        old.setApplication(snip.getApplication());
        old.setVersion(rs.getInt("version"));
        old.setContent(rs.getString("content"));
        old.setMTime(rs.getTimestamp("mTime"));
        old.setMUser(rs.getString("mUser"));
        old.setLabels(new Labels(old, rs.getString("labels")));
        old.setViewCount(rs.getInt("viewCount"));
        return old;
      }, snip.getName(), snip.getApplication(), version);
    return snips.isEmpty() ? null : snips.get(0);
  }

  public void storeVersion(Snip snip) {
    synchronized (snip) {
      // an import can bring its own first version, files are replaced as well
      template.update("DELETE FROM SnipVersion WHERE name=? AND applicationOid=? AND version=?",
                      snip.getName(), snip.getApplication(), snip.getVersion());
      template.update(
        "INSERT INTO SnipVersion (applicationOid, name, version, content, mTime, mUser, labels, viewCount) " +
        "VALUES (?,?,?,?,?,?,?,?)",
        snip.getApplication(), snip.getName(), snip.getVersion(), snip.getContent(),
        snip.getMTime(), snip.getMUser(), snip.getLabels().toString(), snip.getViewCount());
    }
  }

  public List<VersionInfo> getVersionHistory(Snip snip) {
    return template.query(
      "SELECT version, mTime, mUser, viewCount, content FROM SnipVersion " +
      "WHERE name=? AND applicationOid=? ORDER BY version DESC", (rs, row) -> {
        VersionInfo info = new VersionInfo();
        info.setVersion(rs.getInt("version"));
        info.setMTime(rs.getTimestamp("mTime"));
        info.setMUser(rs.getString("mUser"));
        info.setViewCount(rs.getInt("viewCount"));
        info.setSize(rs.getString("content").length());
        return info;
      }, snip.getName(), snip.getApplication());
  }
}
