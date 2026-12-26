package gabriel.components;

import gabriel.Permission;
import gabriel.Principal;
import java.util.List;
import java.util.Set;

public interface AccessManager {
  public boolean checkPermission(Set principals, Permission permission);

  public void addPermission(Principal principal, Permission permission);

  public void addPermission(Principal principal, List permissions);
}
