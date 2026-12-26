package gabriel.components.context;

import gabriel.Principal;
import java.util.Set;

public class OwnerAccessContext implements AccessContext {
  private static Principal owner = new Principal("Owner");
  private Ownable owned;

  public OwnerAccessContext(Ownable owned) {
    this.owned = owned;
  }

  public Set modifyPrincipals(Set principals) {
    if (principals.contains(owner)) {
      return principals;
    }
    if (principals.contains(this.owned.getOwner())) {
      principals.add(owner);
    }
    return principals;
  }
}
