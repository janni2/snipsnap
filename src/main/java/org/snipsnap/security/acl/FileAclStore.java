package org.snipsnap.security.acl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;

public class FileAclStore implements AclStore {
  private static final Logger LOG = LoggerFactory.getLogger(FileAclStore.class);

  private AclParser parser;

  public FileAclStore(AclParser parser) {
    this.parser = parser;
  }

  protected String getAclName(String name) {
    return name + ".acl";
  }

  public Acl getAcl(Principal owner, String name) {
    InputStreamReader input = null;
    Acl acl = null;
    try {
      input = new InputStreamReader(FileAclStore.class.getResourceAsStream(getAclName(name)));
      acl = parse(owner, name, input);
    }
    catch (Exception e) {
      LOG.error("cannot load file: {}", getAclName(name), e);
      acl = new Acl(owner, name);
    }
    return acl;
  }

  public void putAcl(String name, Acl acl) {
  }

  public Acl parse(Principal owner, String name, Reader in) {
    BufferedReader reader = new BufferedReader(in);
    StringBuilder buffer = new StringBuilder();
    try {
      String line = "";
      while (null != (line = reader.readLine())) {
        buffer.append(line);
        buffer.append("\n");
      }
    }
    catch (IOException e) {
      LOG.error("unable to read the access control list", e);
    }
    String input = buffer.toString();
    return this.parser.parse(owner, name, input);
  }
}
