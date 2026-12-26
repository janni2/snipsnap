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
package org.snipsnap.jsp;

import org.snipsnap.security.acl.Permission;
import org.snipsnap.security.acl.OwnerAccessContext;
import org.radeox.util.logging.Logger;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.container.Components;
import org.snipsnap.security.AccessController;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpaceFactory;
import org.snipsnap.api.user.User;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.JspTagException;
import jakarta.servlet.jsp.jstl.core.ConditionalTagSupport;

public class NewCheckPermission extends ConditionalTagSupport {
  protected org.snipsnap.api.snip.Snip snip;
  protected Permission permission;
  protected boolean invertCheck = false;

  /**
   * Set the snip for the context of permission checking.
   *
   * @param snip String with the name of the snip
   */
  public void setName(String snip) {
    this.snip = org.snipsnap.api.snip.SnipSpaceFactory.getInstance().load(snip);
  }

  /**
    * Set the snip for the context of permission checking.
    *
    * @param snip Snip to check permissions
    */
   public void setContext(Snip snip) {
    this.snip = snip;
  }


  public void setInvert(Boolean value) {
    invertCheck = value.booleanValue();
  }

  public void setPermission(String permission) {
    this.permission = new Permission(permission);
  }

  protected boolean condition() throws JspTagException {
    AccessController controller = (AccessController) org.snipsnap.api.container.Components.getComponent(AccessController.class);

    Application app = org.snipsnap.api.app.Application.get();
    User user = app.getUser();
    boolean isTrue = false;
    isTrue = controller.checkPermission(user, permission, new OwnerAccessContext(snip));
    // invert result if necessary
    return (invertCheck ? !isTrue : isTrue);
  }
}
