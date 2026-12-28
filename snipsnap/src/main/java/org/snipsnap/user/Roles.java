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

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * The roles of a user, or the roles a permission is given to. They are stored as a text, separated by colons.
 */
public class Roles {
  /** Whoever created a snip, and all editors. Nobody is given this role, it is only used in {@link Permissions}. */
  public final static String OWNER = "Owner";
  public final static String ADMIN = "Admin";
  public final static String EDITOR = "Editor";
  public final static String NOCOMMENT = "NoComment";

  // the roles an administrator can give to users
  private static final Set<String> ALL = Collections.unmodifiableSet(new TreeSet<>(Set.of(EDITOR, ADMIN, NOCOMMENT)));

  private final Set<String> roles = new TreeSet<>();

  public Roles() {
  }

  public Roles(Roles other) {
    roles.addAll(other.roles);
  }

  public Roles(Set<String> roles) {
    this.roles.addAll(roles);
  }

  public Roles(String text) {
    this(text, ":");
  }

  Roles(String text, String separator) {
    if (text != null) {
      Arrays.stream(text.split(separator)).filter(role -> !role.isEmpty()).forEach(roles::add);
    }
  }

  public static Set<String> allRoles() {
    return ALL;
  }

  // for the setup page
  public Set<String> getAllRoles() {
    return ALL;
  }

  public Set<String> getRoleSet() {
    return Collections.unmodifiableSet(roles);
  }

  public boolean isEmpty() {
    return roles.isEmpty();
  }

  public void add(String role) {
    roles.add(role);
  }

  public void remove(String role) {
    roles.remove(role);
  }

  public boolean contains(String role) {
    return roles.contains(role);
  }

  public boolean containsAny(Roles other) {
    return !Collections.disjoint(roles, other.roles);
  }

  String join(String separator) {
    return String.join(separator, roles);
  }

  @Override
  public String toString() {
    return join(":");
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Roles that && roles.equals(that.roles);
  }

  @Override
  public int hashCode() {
    return roles.hashCode();
  }
}
