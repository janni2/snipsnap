package org.snipsnap.security.acl;

import java.util.HashSet;
import java.util.Set;

public class Subject {
  private static ThreadLocal<Subject> subject = new ThreadLocal<>() {

    protected synchronized Subject initialValue() {
      return new Subject("Unknown");
    }
  };
  private String name;
  private Set<Principal> principals;

  public static void set(Subject newSubject) {
    subject.set(newSubject);
  }

  public static Subject get() {
    return subject.get();
  }

  public Subject(String name) {
    this.name = name;
    this.principals = new HashSet<>();
  }

  public String getName() {
    return this.name;
  }

  public Set<Principal> getPrincipals() {
    return this.principals;
  }

  public void setPrincipals(Set<Principal> principals) {
    this.principals = new HashSet<>(principals);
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
