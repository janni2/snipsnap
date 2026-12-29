package org.snipsnap.snip.storage;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.security.AccessKey;
import org.snipsnap.security.AccessKeyStorage;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/** Keeps each access key in a file of its own. */
public class FileAccessKeyStorage implements AccessKeyStorage {
  private final PropertiesDirectory files;

  public FileAccessKeyStorage(Configuration config) {
    files = new PropertiesDirectory(config, "keys");
  }

  @Override
  public synchronized void create(AccessKey key) {
    Properties values = new Properties();
    values.setProperty("login", key.login());
    values.setProperty("name", key.name());
    values.setProperty("hash", key.hash());
    values.setProperty("purpose", key.purpose().name());
    values.setProperty("write", String.valueOf(key.write()));
    values.setProperty("created", key.created().toString());
    if (key.expires() != null) {
      values.setProperty("expires", key.expires().toString());
    }
    if (key.lastUsed() != null) {
      values.setProperty("lastUsed", key.lastUsed().toString());
    }
    files.store(key.id(), values);
  }

  @Override
  public synchronized AccessKey load(String id) {
    Properties values = files.load(id);
    if (values == null) {
      return null;
    }
    return new AccessKey(id, values.getProperty("login"), values.getProperty("name"), values.getProperty("hash"),
      AccessKey.Purpose.valueOf(values.getProperty("purpose")), Boolean.parseBoolean(values.getProperty("write")),
      LocalDate.parse(values.getProperty("created")), parse(values.getProperty("expires")), parse(values.getProperty("lastUsed")));
  }

  @Override
  public synchronized List<AccessKey> loadAll(String login) {
    return files.ids().stream().map(this::load).filter(key -> key != null && key.login().equals(login))
      .sorted(Comparator.comparing(AccessKey::created).thenComparing(AccessKey::id)).toList();
  }

  @Override
  public synchronized void setLastUsed(String id, LocalDate day) {
    AccessKey key = load(id);
    if (key != null) {
      create(new AccessKey(id, key.login(), key.name(), key.hash(), key.purpose(), key.write(), key.created(), key.expires(), day));
    }
  }

  @Override
  public synchronized void remove(String id) {
    files.remove(id);
  }

  private static LocalDate parse(String day) {
    return day == null ? null : LocalDate.parse(day);
  }
}
