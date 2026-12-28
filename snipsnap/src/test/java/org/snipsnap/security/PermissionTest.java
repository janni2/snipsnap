package org.snipsnap.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PermissionTest extends SnipTestSupport {
  private static final String USERS = "user muted owner editor admin first";

  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
    // the user of the installation is an administrator without having the role
    Application.get().getConfiguration().setAdminLogin("first");
  }

  private static User user(String name) {
    User user = new User(name, "", "");
    user.setGuest("guest".equals(name));
    user.setNonUser("robot".equals(name));
    user.setRoles(new Roles(switch (name) {
      case "muted" -> Roles.NOCOMMENT;
      case "editor" -> Roles.EDITOR;
      case "admin" -> Roles.ADMIN;
      default -> "";
    }));
    return user;
  }

  private static String allowed(Permission permission, String locks) {
    Snip snip = SnipFactory.createSnip("page", "content");
    snip.setCUser("owner");
    snip.setPermissions(new Permissions(locks));
    return Stream.of("guest", "robot", "user", "muted", "owner", "editor", "admin", "first")
      .filter(name -> permission.isAllowed(user(name), snip)).collect(Collectors.joining(" "));
  }

  @Test
  public void testRoles() {
    for (Permission permission : Permission.values()) {
      assertEquals(switch (permission) {
        case VIEW_RAW_SNIP, CREATE_SNIP, EDIT_SNIP -> USERS;
        case POST_COMMENT -> "user owner editor admin first";
        case COPY_SNIP, ADD_ATTACHMENT, POST_BLOG, EDIT_COMMENT, VIEW_PERMISSIONS -> "editor admin first";
        case REMOVE_SNIP, REMOVE_COMMENT -> "admin first";
      }, allowed(permission, ""), permission.name());
    }
  }

  @Test
  public void testLockedForEditing() {
    assertEquals("owner editor admin first", allowed(Permission.EDIT_SNIP, "Edit:Owner"));
    assertEquals("editor admin first", allowed(Permission.EDIT_SNIP, "Edit:Editor"));
    assertEquals("admin first", allowed(Permission.EDIT_SNIP, "Edit:Admin|Attach:Admin"));
    assertEquals("admin first", allowed(Permission.EDIT_SNIP, "Edit:"));
    assertEquals(USERS, allowed(Permission.EDIT_SNIP, "Attach:Admin"));
    assertEquals(USERS, allowed(Permission.VIEW_RAW_SNIP, "Edit:Admin"));
  }

  @Test
  public void testLockedForAttachments() {
    assertEquals("editor admin first", allowed(Permission.ADD_ATTACHMENT, "Edit:Owner"));
    assertEquals("admin first", allowed(Permission.ADD_ATTACHMENT, "Edit:Admin"));
    assertEquals("admin first", allowed(Permission.ADD_ATTACHMENT, "Attach:Admin"));
  }

  @Test
  public void testWithoutSnipOrUser() {
    assertTrue(Permission.EDIT_SNIP.isAllowed(user("user"), null));
    assertFalse(Permission.EDIT_SNIP.isAllowed(user("guest"), null));
    assertFalse(Permission.EDIT_SNIP.isAllowed(null, null));
  }

  @Test
  public void testChangedRole() {
    User user = user("user");
    assertFalse(Permission.COPY_SNIP.isAllowed(user, null));
    user.setRoles(new Roles(Roles.EDITOR));
    assertTrue(Permission.COPY_SNIP.isAllowed(user, null));
  }

  @Test
  public void testStoredText() {
    Permissions permissions = new Permissions("Edit:Editor,Admin|Attach:Admin");
    assertEquals("Attach:Admin|Edit:Admin,Editor", permissions.toString());
    permissions.remove(Permissions.ATTACH_TO_SNIP, Roles.ADMIN);
    permissions.remove(Permissions.EDIT_SNIP, Roles.EDITOR);
    assertEquals("Edit:Admin", permissions.toString());
    assertEquals("Edit:", new Permissions("Edit:").toString());
    assertEquals("", new Permissions((String) null).toString());
    assertEquals("Admin:Editor", new Roles("Editor:Admin").toString());
  }
}
