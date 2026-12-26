package gabriel.components.parser;

import gabriel.Permission;
import gabriel.Principal;
import gabriel.acl.Acl;
import gabriel.acl.AclEntry;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.StringTokenizer;

public class AclParser {
  public Acl parse(Principal owner, String name, String input) {
    int PRINCIPAL;
    boolean negative = false;
    Principal principal = null;
    ArrayList<Permission> permissions = new ArrayList<Permission>();
    Acl acl = new Acl(owner, name);
    int PERMISSIONS = 1;
    int state = PRINCIPAL = 2;
    StringTokenizer stringTokenizer = new StringTokenizer(input, " \n{}", true);
    while (stringTokenizer.hasMoreTokens()) {
      String t = stringTokenizer.nextToken();
      if (" ".equals(t) || "\n".equals(t)) continue;
      if ("{".equals(t)) {
        state = PERMISSIONS;
        continue;
      }
      if ("}".equals(t)) {
        state = PRINCIPAL;
        AclEntry entry = new AclEntry(principal);
        Iterator iterator = permissions.iterator();
        while (iterator.hasNext()) {
          Permission permission = (Permission)iterator.next();
          entry.addPermission(permission);
        }
        if (negative) {
          entry.setNegativePermissions();
          negative = false;
        }
        acl.addEntry(owner, entry);
        permissions = new ArrayList();
        principal = null;
        continue;
      }
      if (state == PRINCIPAL) {
        if (t.startsWith("-")) {
          negative = true;
          t = t.substring(1);
        }
        if ("".equals(t)) continue;
        principal = new Principal(t);
        continue;
      }
      if (state != PERMISSIONS) continue;
      permissions.add(new Permission(t));
    }
    return acl;
  }
}
