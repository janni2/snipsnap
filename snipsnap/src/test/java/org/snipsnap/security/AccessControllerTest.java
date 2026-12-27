package org.snipsnap.security;

import org.junit.jupiter.api.Test;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;
import org.snipsnap.security.acl.Permission;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Who may change a snip that says so itself. */
public class AccessControllerTest extends SnipTestSupport {
  private final AccessController controller = new DefaultAccessController();

  private void check(Permission permission, String permissions, boolean owner, boolean user, boolean editor, boolean admin) {
    Snip snip = SnipFactory.createSnip("page", TEST_CONTENT);
    snip.setCUser("owner");
    snip.setPermissions(new Permissions(permissions));
    assertEquals(owner, isAllowed("owner", "", permission, snip), "owner, " + permissions);
    assertEquals(user, isAllowed("user", "", permission, snip), "user, " + permissions);
    assertEquals(editor, isAllowed("editor", Roles.EDITOR, permission, snip), "editor, " + permissions);
    assertEquals(admin, isAllowed("root", Roles.ADMIN, permission, snip), "admin, " + permissions);
  }

  private boolean isAllowed(String login, String roles, Permission permission, Snip snip) {
    User user = new User(login, "", "");
    user.setRoles(new Roles(roles));
    return controller.checkPermission(user, permission, snip);
  }

  @Test
  public void testEdit() {
    check(AccessController.EDIT_SNIP, "", true, true, true, true);
    check(AccessController.EDIT_SNIP, "Edit:Owner", true, false, true, true);
    check(AccessController.EDIT_SNIP, "Edit:Editor", false, false, true, true);
    check(AccessController.EDIT_SNIP, "Edit:Admin|Attach:Admin", false, false, false, true);
  }

  @Test
  public void testAttach() {
    check(AccessController.ADD_ATTACHMENT, "", false, false, true, true);
    check(AccessController.ADD_ATTACHMENT, "Edit:Admin", false, false, false, true);
    check(AccessController.ADD_ATTACHMENT, "Attach:Admin", false, false, false, true);
  }
}
