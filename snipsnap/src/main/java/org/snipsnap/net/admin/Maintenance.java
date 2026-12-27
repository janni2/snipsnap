/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002,2003 Fraunhofer Gesellschaft
 * Fraunhofer Institut for Computer Architecture and Software Technology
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
package org.snipsnap.net.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.snip.ReferrerBlacklist;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Looks for snips that lost their connection to others and for links from spammers, and repairs them.
 *
 * @author Matthias L. Jugel
 */
public class Maintenance implements SetupHandler {
  private static final Logger LOG = LoggerFactory.getLogger(Maintenance.class);

  private static final Pattern COMMENT = Pattern.compile("comment-(.+)-[^-]*");
  private static final Pattern OLD_POST = Pattern.compile("\\d{4}-\\d\\d-\\d\\d");

  private final ObjectProvider<SnipSpace> space;
  private final Map<String, Worker> workers = new ConcurrentHashMap<>();

  public Maintenance(ObjectProvider<SnipSpace> space) {
    this.space = space;
  }

  public String getName() {
    return "maintenance";
  }

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    String appOid = (String) Application.get().getObject(Application.OID);
    Worker worker = workers.get(appOid);
    if (null == worker || !worker.isAlive()) {
      if (request.getParameter("check") != null) {
        worker = start(appOid, null);
      } else if (request.getParameter("dorepair") != null && null != worker) {
        worker = start(appOid, worker);
      } else {
        request.getSession().removeAttribute("running");
        if (null != worker) {
          request.setAttribute("fixComments", worker.comments);
          request.setAttribute("fixParents", worker.posts);
          request.setAttribute("notFixable", worker.notFixable);
          request.setAttribute("spamedSnips", worker.spam.size());
        }
        return errors;
      }
    }
    request.getSession().setAttribute("running", Map.of("max", worker.max, "current", worker.current,
                                                        "maintenance", null == worker.found ? "checking" : "repairing"));
    return errors;
  }

  private Worker start(String appOid, Worker found) {
    Worker worker = new Worker(appOid, found);
    worker.start();
    workers.put(appOid, worker);
    return worker;
  }

  /** The name of the commented snip, null if this is not a comment or if it knows the name. */
  private static String lostComment(Snip snip) {
    Matcher comment = COMMENT.matcher(snip.getName());
    return isEmpty(snip.getCommentedName()) && comment.matches() ? comment.group(1) : null;
  }

  private static boolean isLostPost(Snip snip) {
    return isEmpty(snip.getParentName()) && OLD_POST.matcher(snip.getName()).matches();
  }

  private static boolean isSpam(String url) {
    return !ReferrerBlacklist.allows(url);
  }

  private static boolean isEmpty(String name) {
    return null == name || name.isEmpty();
  }

  private class Worker extends Thread {
    private final List<Snip> comments = new ArrayList<>();
    private final List<Snip> posts = new ArrayList<>();
    private final List<Snip> spam = new ArrayList<>();
    private final List<Snip> notFixable = new ArrayList<>();

    private final String appOid;
    private final Worker found;
    private volatile int max = 0;
    private volatile int current = 0;

    /** @param found the result of the check that is repaired now, null to check */
    Worker(String appOid, Worker found) {
      this.appOid = appOid;
      this.found = found;
    }

    public void run() {
      Application.get().storeObject(Application.OID, appOid);
      SnipSpace space = Maintenance.this.space.getObject();
      if (null == found) {
        List<Snip> snips = space.getAll();
        max = snips.size();
        forEach(snips, snip -> check(snip, space));
      } else {
        max = found.comments.size() + found.posts.size() + found.spam.size();
        forEach(found.comments, snip -> {
          snip.setCommentedName(lostComment(snip));
          space.systemStore(snip);
        });
        forEach(found.posts, snip -> {
          snip.setParentName("start");
          space.systemStore(snip);
        });
        forEach(found.spam, snip -> {
          if (snip.getBackLinks().removeIf(Maintenance::isSpam)) {
            space.systemStore(snip);
          }
        });
      }
    }

    private void forEach(List<Snip> snips, Consumer<Snip> action) {
      for (Snip snip : snips) {
        try {
          action.accept(snip);
        } catch (RuntimeException e) {
          LOG.error("maintenance of '{}' failed", snip.getName(), e);
        }
        current++;
      }
    }

    private void check(Snip snip, SnipSpace space) {
      String commentedName = lostComment(snip);
      if (null != commentedName) {
        LOG.warn("snip '{}' does not know its commented snip '{}'", snip.getName(), commentedName);
        (space.exists(commentedName) ? comments : notFixable).add(snip);
      }
      if (isLostPost(snip)) {
        LOG.warn("snip '{}' does not know its parent", snip.getName());
        posts.add(snip);
      }
      for (String url : snip.getBackLinks()) {
        if (isSpam(url)) {
          spam.add(snip);
          break;
        }
      }
    }
  }
}
