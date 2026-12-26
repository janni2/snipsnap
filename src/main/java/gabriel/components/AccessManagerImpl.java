package gabriel.components;

import gabriel.Permission;
import gabriel.Principal;
import gabriel.acl.Acl;
import gabriel.acl.AclEntry;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class AccessManagerImpl implements AccessManager {
  private Acl acl;
  private Principal owner;
  private AclStore store;

  public AccessManagerImpl(AclStore store) {
    this.store = store;
    this.owner = new Principal("owner");
    this.acl = store.getAcl(this.owner, getDefaultAclName());
  }

  protected String getDefaultAclName() {
    return "access";
  }

  public boolean checkPermission(Set principals, Permission permission) {
    return this.acl.checkPermission(principals, permission);
  }

  public void addEntry(AclEntry entry) {
    this.acl.addEntry(this.owner, entry);
  }

  public void addPermission(Principal principal, List permissions) {
    AclEntry entry = new AclEntry(principal);
    Iterator iterator = permissions.iterator();
    while (iterator.hasNext()) {
      Permission permission = (Permission)iterator.next();
      entry.addPermission(permission);
    }
    addEntry(entry);
  }

  public void addPermission(Principal principal, Permission permission) {
    AclEntry entry = new AclEntry(principal);
    entry.addPermission(permission);
    addEntry(entry);
  }
}
