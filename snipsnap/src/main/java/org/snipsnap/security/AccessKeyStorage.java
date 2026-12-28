package org.snipsnap.security;

import java.time.LocalDate;
import java.util.List;

public interface AccessKeyStorage {
  void create(AccessKey key);

  /** @return null if there is no such key */
  AccessKey load(String id);

  List<AccessKey> loadAll(String login);

  /** Does nothing if the key was removed in the meantime. */
  void setLastUsed(String id, LocalDate day);

  void remove(String id);
}
