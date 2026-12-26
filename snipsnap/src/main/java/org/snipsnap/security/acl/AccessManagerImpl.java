package org.snipsnap.security.acl;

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

  public boolean checkPermission(Set<Principal> principals, Permission permission) {
    return this.acl.checkPermission(principals, permission);
  }

  public void addEntry(AclEntry entry) {
    this.acl.addEntry(this.owner, entry);
  }

  public void addPermission(Principal principal, List<Permission> permissions) {
    AclEntry entry = new AclEntry(principal);
    Iterator<Permission> iterator = permissions.iterator();
    while (iterator.hasNext()) {
      Permission permission = iterator.next();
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
