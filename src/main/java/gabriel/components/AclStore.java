package gabriel.components;

import gabriel.Principal;
import gabriel.acl.Acl;

public interface AclStore {
  public Acl getAcl(Principal owner, String name);

  public void putAcl(String name, Acl acl);
}
