package org.snipsnap.api.snip;

/** Is published when a snip was created or changed, and before it is removed. */
public record SnipEvent(Type type, Snip snip) {
  public enum Type {CREATED, CHANGED, REMOVED}
}
