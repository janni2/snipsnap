package org.snipsnap.snip.storage;

import org.snipsnap.api.config.Configuration;
import org.snipsnap.security.AccessKey;
import org.snipsnap.security.AccessKeyStorage;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/** Keeps each access key in a file of its own. */
public class FileAccessKeyStorage implements AccessKeyStorage {
  private static final String SUFFIX = ".properties";

  private final Configuration config;

  public FileAccessKeyStorage(Configuration config) {
    this.config = config;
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
    Path file = file(key.id());
    Path written = file.resolveSibling(key.id() + ".new");
    try {
      Files.createDirectories(file.getParent());
      try (Writer out = Files.newBufferedWriter(written)) {
        values.store(out, null);
      }
      Files.move(written, file, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new UncheckedIOException("unable to store an access key", e);
    }
  }

  @Override
  public synchronized AccessKey load(String id) {
    Path file = file(id);
    if (!Files.isRegularFile(file)) {
      return null;
    }
    Properties values = new Properties();
    try (Reader in = Files.newBufferedReader(file)) {
      values.load(in);
    } catch (IOException e) {
      throw new UncheckedIOException("unable to load an access key", e);
    }
    return new AccessKey(id, values.getProperty("login"), values.getProperty("name"), values.getProperty("hash"),
      AccessKey.Purpose.valueOf(values.getProperty("purpose")), Boolean.parseBoolean(values.getProperty("write")),
      LocalDate.parse(values.getProperty("created")), parse(values.getProperty("expires")), parse(values.getProperty("lastUsed")));
  }

  @Override
  public synchronized List<AccessKey> loadAll(String login) {
    if (!Files.isDirectory(directory())) {
      return List.of();
    }
    try (Stream<Path> files = Files.list(directory())) {
      return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(SUFFIX))
        .map(name -> load(name.substring(0, name.length() - SUFFIX.length())))
        .filter(key -> key.login().equals(login))
        .sorted(Comparator.comparing(AccessKey::created).thenComparing(AccessKey::id)).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("unable to load the access keys", e);
    }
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
    try {
      Files.deleteIfExists(file(id));
    } catch (IOException e) {
      throw new UncheckedIOException("unable to remove an access key", e);
    }
  }

  private static LocalDate parse(String day) {
    return day == null ? null : LocalDate.parse(day);
  }

  private Path directory() {
    return Path.of(config.getFileStore(), "keys");
  }

  private Path file(String id) {
    if (!id.matches("[0-9a-f]+")) {
      throw new IllegalArgumentException("not the id of a key");
    }
    return directory().resolve(id + SUFFIX);
  }
}
