package org.snipsnap.security.acl;

import java.util.List;
import java.util.Set;

public interface AccessManager {
  public boolean checkPermission(Set<Principal> principals, Permission permission);

  public void addPermission(Principal principal, Permission permission);

  public void addPermission(Principal principal, List<Permission> permissions);
}
