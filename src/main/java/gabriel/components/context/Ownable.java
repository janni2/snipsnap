package gabriel.components.context;

import gabriel.Principal;

public interface Ownable {
  public void setOwner(Principal owner);

  public Principal getOwner();

  public boolean isOwner(Principal owner);
}
