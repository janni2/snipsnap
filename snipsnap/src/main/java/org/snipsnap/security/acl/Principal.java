package org.snipsnap.security.acl;

public class Principal {
  private String name;

  public Principal(String name) {
    this.name = name;
  }

  public String getName() {
    return this.name;
  }

  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Principal)) {
      return false;
    }
    Principal principal = (Principal)o;
    return this.name.equals(principal.name);
  }

  public int hashCode() {
    return this.name.hashCode();
  }

  public String toString() {
    return "(" + this.name + ")";
  }
}
