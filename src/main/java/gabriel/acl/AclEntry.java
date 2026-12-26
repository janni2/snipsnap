package gabriel.acl;

import gabriel.Permission;
import gabriel.Principal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class AclEntry {
  private List permissions;
  private Principal principal;
  private boolean negative;

  public AclEntry(Principal principal) {
    this.principal = principal;
    this.permissions = new ArrayList();
    this.negative = false;
  }

  public void setPrincipal(Principal principal) {
    this.principal = principal;
  }

  public Principal getPrincipal() {
    return this.principal;
  }

  public void setNegativePermissions() {
    this.negative = true;
  }

  public boolean isNegative() {
    return this.negative;
  }

  public boolean addPermission(Permission permission) {
    if (!this.permissions.contains(permission)) {
      return this.permissions.add(permission);
    }
    return true;
  }

  public boolean removePermission(Permission permission) {
    return this.permissions.remove(permission);
  }

  public boolean checkPermission(Permission checkPermission) {
    boolean hasPermission = false;
    Iterator iterator = this.permissions.iterator();
    while (iterator.hasNext()) {
      Permission permission = (Permission)iterator.next();
      if (!permission.implies(checkPermission)) continue;
      hasPermission = true;
    }
    return hasPermission;
  }

  public List permissions() {
    return this.permissions;
  }

  public String toString() {
    return "(" + this.principal + ": " + this.permissions + ")";
  }
}
