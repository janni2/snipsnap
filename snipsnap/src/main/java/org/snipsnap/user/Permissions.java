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

package org.snipsnap.user;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Locks of a snip: the roles that may do something with it. Whatever is not mentioned is not locked.
 * They are stored with the snip as a text like <code>Edit:Admin,Editor|Attach:Admin</code>.
 * {@link org.snipsnap.security.Permission} decides with them what a user may do.
 */
public class Permissions {
  public final static String EDIT_SNIP = "Edit";
  public final static String ATTACH_TO_SNIP = "Attach";

  private final Map<String, Roles> permissions = new TreeMap<>();

  public Permissions() {
  }

  public Permissions(String text) {
    if (text != null) {
      for (String entry : text.split("\\|")) {
        if (!entry.isEmpty()) {
          String[] parts = entry.split(":", 2);
          // without roles only administrators have the permission
          permissions.put(parts[0], parts.length > 1 ? new Roles(parts[1], ",") : new Roles());
        }
      }
    }
  }

  public void add(String permission, String role) {
    permissions.computeIfAbsent(permission, key -> new Roles()).add(role);
  }

  /** Removes the lock with the last role. */
  public void remove(String permission, String role) {
    permissions.computeIfPresent(permission, (key, roles) -> {
      roles.remove(role);
      return roles.isEmpty() ? null : roles;
    });
  }

  /** Is there no lock, or is one of the roles allowed? */
  public boolean check(String permission, Roles roles) {
    Roles allowed = permissions.get(permission);
    return allowed == null || allowed.containsAny(roles);
  }

  @Override
  public String toString() {
    return permissions.entrySet().stream()
      .map(entry -> entry.getKey() + ":" + entry.getValue().join(","))
      .collect(Collectors.joining("|"));
  }
}
