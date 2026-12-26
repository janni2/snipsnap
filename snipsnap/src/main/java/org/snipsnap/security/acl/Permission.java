package org.snipsnap.security.acl;

public class Permission {
  private String name;

  public Permission(String name) {
    this.name = name;
  }

  public boolean implies(Permission other) {
    return equals(other);
  }

  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Permission)) {
      return false;
    }
    Permission permission = (Permission)o;
    return !(this.name != null ? !this.name.equals(permission.name) : permission.name != null);
  }

  public int hashCode() {
    return this.name != null ? this.name.hashCode() : 0;
  }

  public String toString() {
    return "(" + this.name + ")";
  }
}
