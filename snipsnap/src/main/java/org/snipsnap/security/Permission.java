package org.snipsnap.security;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;

/**
 * What users may do. This is the only place that decides it:
 * guests, robots and programs with a key for reading may change nothing, administrators may do everything, and a snip
 * can have {@link Permissions} that lock it for some users.
 */
public enum Permission {
  VIEW_RAW_SNIP, CREATE_SNIP, EDIT_SNIP, POST_COMMENT,
  COPY_SNIP(Roles.EDITOR), ADD_ATTACHMENT(Roles.EDITOR), POST_BLOG(Roles.EDITOR), EDIT_COMMENT(Roles.EDITOR),
  VIEW_PERMISSIONS(Roles.EDITOR),
  REMOVE_SNIP(Roles.ADMIN), REMOVE_COMMENT(Roles.ADMIN);

  // null if every user has the permission
  private final String role;

  Permission() {
    this(null);
  }

  Permission(String role) {
    this.role = role;
  }

  /**
   * @param snip the snip to work with, null if there is none
   */
  public boolean isAllowed(User user, Snip snip) {
    if (user == null || user.isGuest() || user.isNonUser() || user.isReadOnly() && this != VIEW_RAW_SNIP) {
      return false;
    }
    if (user.isAdmin()) {
      return true;
    }
    Roles roles = user.getRoles();
    if (role != null && !roles.contains(role) || this == POST_COMMENT && roles.contains(Roles.NOCOMMENT)) {
      return false;
    }
    return snip == null || switch (this) {
      case EDIT_SNIP -> isUnlocked(snip, Permissions.EDIT_SNIP, user);
      // who may not change a snip may not change its attachments either
      case ADD_ATTACHMENT -> isUnlocked(snip, Permissions.EDIT_SNIP, user)
        && isUnlocked(snip, Permissions.ATTACH_TO_SNIP, user);
      default -> true;
    };
  }

  private static boolean isUnlocked(Snip snip, String permission, User user) {
    Roles roles = new Roles(user.getRoles());
    // editors may do what the owner may do
    if (roles.contains(Roles.EDITOR) || user.getLogin().equals(snip.getCUser())) {
      roles.add(Roles.OWNER);
    }
    return snip.getPermissions().check(permission, roles);
  }
}
