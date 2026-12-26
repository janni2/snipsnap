package org.snipsnap.security.acl;

import java.util.HashSet;
import java.util.Set;

public class Subject {
  private static ThreadLocal subject = new ThreadLocal(){

    protected synchronized Object initialValue() {
      return new Subject("Unknown");
    }
  };
  private String name;
  private Set principals;

  public static void set(Subject newSubject) {
    subject.set(newSubject);
  }

  public static Subject get() {
    return (Subject)subject.get();
  }

  public Subject(String name) {
    this.name = name;
    this.principals = new HashSet();
  }

  public String getName() {
    return this.name;
  }

  public Set getPrincipals() {
    return this.principals;
  }

  public void setPrincipals(Set principals) {
    this.principals = new HashSet(principals);
  }

  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Subject)) {
      return false;
    }
    Subject subject = (Subject)o;
    if (!this.name.equals(subject.name)) {
      return false;
    }
    return ((Object)this.principals).equals(subject.principals);
  }

  public int hashCode() {
    return this.name.hashCode() + ((Object)this.principals).hashCode();
  }
}
