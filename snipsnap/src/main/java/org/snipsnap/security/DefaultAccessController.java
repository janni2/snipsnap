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

package org.snipsnap.security;

import org.snipsnap.security.acl.Permission;
import org.snipsnap.security.acl.Subject;
import org.snipsnap.security.acl.AccessManager;
import org.snipsnap.security.acl.AccessManagerImpl;
import org.snipsnap.security.acl.AclStore;
import org.snipsnap.security.acl.AccessContext;
import org.snipsnap.security.acl.OwnerAccessContext;
import org.snipsnap.security.acl.FileAclStore;
import org.snipsnap.security.acl.AclParser;
import org.snipsnap.api.user.User;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;

/**
 * Check for access to resources and operations
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */

public class DefaultAccessController implements AccessController {
  private AccessManager manager;
  private static final Permission VIEW_LOGIN_PERMISSION = new Permission("VIEW_LOGIN");

  public DefaultAccessController() {
    AclStore store = new FileAclStore(new AclParser());
    manager = new AccessManagerImpl(store);
  }

  public boolean checkPermission(User user, Permission permission, Snip snip) {
    return checkPermission(user, permission, new OwnerAccessContext(snip)) && isAllowedBy(snip, user, permission);
  }

  /**
   * A snip can say itself who may change it, "Edit:Admin" for example. Administrators always may,
   * and editors may change what belongs to somebody else.
   */
  private boolean isAllowedBy(Snip snip, User user, Permission permission) {
    boolean attach = AccessController.ADD_ATTACHMENT.equals(permission);
    if (snip == null || user.isAdmin() || !(attach || AccessController.EDIT_SNIP.equals(permission))) {
      return true;
    }
    Roles roles = new Roles(user.getRoles());
    if (roles.contains(Roles.EDITOR) || user.getLogin().equals(snip.getCUser())) {
      roles.add(Roles.OWNER);
    }
    Permissions permissions = snip.getPermissions();
    return permissions.check(Permissions.EDIT_SNIP, roles)
        && (!attach || permissions.check(Permissions.ATTACH_TO_SNIP, roles));
  }

  public boolean checkPermission(User user, Permission permission, AccessContext context) {
    Subject subject = user.getSubject();

    boolean hasPermission;
    if (VIEW_LOGIN_PERMISSION.equals(permission)) {
      hasPermission = user.isGuest();
    } else {
      hasPermission = manager.checkPermission(subject.getPrincipals(), permission);
    }
    return hasPermission;
  }
}