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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.user.User;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DefaultPermissionManagerTest {

  private AuthenticationService service;

  @BeforeEach
  protected void setUp() throws Exception {
    service = new AuthenticationService() {
      public User authenticate(String login, String passwd) {
        return null;
      }

      public User authenticate(String login, String passwd, boolean encrypted) {
        return null;
      }
      public User authenticate(String login) {
        return null;
      }

      public boolean isAuthenticated(User user) {
        return false;
      }
    };
  }

  @Test
  public void testInit() {
    PermissionManager manager = new DefaultPermissionManager(service);
    assertNotNull(manager, "PermissionManager not null");
  }

  @Test
  public void testEditorHasRemoveSnipPermission() {
    PermissionManager manager = new DefaultPermissionManager(service);

    User user = new User("test", "testpw", "testmail");
    Roles roles = new Roles();
    roles.add("Editor");
    user.setRoles(roles);
    assertTrue(manager.check(Permission.REMOVE_SNIP, user, null), "Editor has REMOVE_SNIP permission");

  }
}

