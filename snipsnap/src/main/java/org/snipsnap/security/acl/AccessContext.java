package org.snipsnap.security.acl;

import java.util.Set;

public interface AccessContext {
  public Set<Principal> modifyPrincipals(Set<Principal> principals);
}
