package gabriel.acl;

import gabriel.Permission;
import gabriel.Principal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class Acl {
  private String name;
  private List entries = new ArrayList();
  private Principal owner;

  public Acl(Principal owner, String name) {
    this.name = name;
    this.owner = owner;
  }

  public void setName(Principal owner, String name) throws SecurityException {
    if (owner != this.owner) {
      throw new SecurityException(owner + " is not owner of " + name);
    }
    this.name = name;
  }

  public String getName() {
    return this.name;
  }

  public boolean addEntry(Principal owner, AclEntry aclEntry) throws SecurityException {
    if (owner != this.owner) {
      throw new SecurityException(owner + " is not owner of " + this.name);
    }
    return this.entries.add(aclEntry);
  }

  public boolean removeEntry(Principal owner, AclEntry aclEntry) throws SecurityException {
    if (owner != this.owner) {
      throw new SecurityException(owner + " is not owner of " + this.name);
    }
    return this.entries.remove(aclEntry);
  }

  public List entries() {
    return this.entries;
  }

  public boolean checkPermission(Set principals, Permission permission) {
    // a denial always wins
    boolean hasPermission = false;
    Iterator iterator = principals.iterator();
    while (iterator.hasNext()) {
      int value = checkPermission((Principal) iterator.next(), permission);
      if (value == -1) {
        return false;
      }
      hasPermission |= value == 1;
    }
    return hasPermission;
  }

  public int checkPermission(Principal principal, Permission checkPermission) {
    boolean hasPermission = false;
    boolean hasNotPermission = false;
    Iterator iterator = this.entries.iterator();
    while (iterator.hasNext()) {
      AclEntry entry = (AclEntry)iterator.next();
      if (!entry.getPrincipal().equals(principal) || !entry.checkPermission(checkPermission)) continue;
      if (entry.isNegative()) {
        hasNotPermission = true;
        continue;
      }
      hasPermission = true;
    }
    if (hasNotPermission) {
      return -1;
    }
    if (hasPermission) {
      return 1;
    }
    return 0;
  }

  public void setOwner(Principal owner, Principal newOwner) throws SecurityException {
    if (owner != this.owner) {
      throw new SecurityException(owner + " is not owner of " + this.name);
    }
    this.owner = newOwner;
  }

  public boolean isOwner(Principal owner) {
    return owner == this.owner;
  }

  public String toString() {
    return "(" + this.name + ":" + this.entries.toString() + ")";
  }
}
