package org.snipsnap.jsp;

import jakarta.servlet.jsp.jstl.core.ConditionalTagSupport;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.security.Permission;

/**
 * Shows its content only if the current user has a permission, or has it not.
 */
public class CheckTag extends ConditionalTagSupport {
  private Permission permission;
  private Snip snip;
  private boolean invert;

  public void setPermission(String permission) {
    this.permission = Permission.valueOf(permission);
  }

  public void setContext(Snip snip) {
    this.snip = snip;
  }

  public void setInvert(Boolean invert) {
    this.invert = invert;
  }

  @Override
  protected boolean condition() {
    return permission.isAllowed(Application.get().getUser(), snip) != invert;
  }
}
