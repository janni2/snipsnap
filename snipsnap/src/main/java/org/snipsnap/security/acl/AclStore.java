package org.snipsnap.security.acl;


public interface AclStore {
  public Acl getAcl(Principal owner, String name);

  public void putAcl(String name, Acl acl);
}
