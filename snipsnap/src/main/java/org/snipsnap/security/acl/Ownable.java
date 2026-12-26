package org.snipsnap.security.acl;


public interface Ownable {
  public void setOwner(Principal owner);

  public Principal getOwner();

  public boolean isOwner(Principal owner);
}
