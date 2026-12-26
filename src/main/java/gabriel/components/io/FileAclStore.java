package gabriel.components.io;

import gabriel.Principal;
import gabriel.acl.Acl;
import gabriel.components.AclStore;
import gabriel.components.parser.AclParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;

public class FileAclStore implements AclStore {
  private AclParser parser;

  public FileAclStore(AclParser parser) {
    this.parser = parser;
  }

  protected String getAclName(String name) {
    return "/gabriel/" + name + ".acl";
  }

  public Acl getAcl(Principal owner, String name) {
    InputStreamReader input = null;
    Acl acl = null;
    try {
      input = new InputStreamReader(gabriel.components.io.FileAclStore.class.getResourceAsStream(getAclName(name)));
      acl = parse(owner, name, input);
    }
    catch (Exception e) {
      System.err.println("Cannot load file: " + getAclName(name));
      acl = new Acl(owner, name);
      e.printStackTrace();
    }
    return acl;
  }

  public void putAcl(String name, Acl acl) {
  }

  public Acl parse(Principal owner, String name, Reader in) {
    BufferedReader reader = new BufferedReader(in);
    StringBuffer buffer = new StringBuffer();
    try {
      String line = "";
      while (null != (line = reader.readLine())) {
        buffer.append(line);
        buffer.append("\n");
      }
    }
    catch (IOException e) {
      e.printStackTrace();
    }
    String input = buffer.toString();
    return this.parser.parse(owner, name, input);
  }
}
