package org.snipsnap.security.acl;

import java.util.Set;

public class OwnerAccessContext implements AccessContext {
  private static Principal owner = new Principal("Owner");
  private Ownable owned;

  public OwnerAccessContext(Ownable owned) {
    this.owned = owned;
  }

  public Set<Principal> modifyPrincipals(Set<Principal> principals) {
    if (principals.contains(owner)) {
      return principals;
    }
    if (principals.contains(this.owned.getOwner())) {
      principals.add(owner);
    }
    return principals;
  }
}
