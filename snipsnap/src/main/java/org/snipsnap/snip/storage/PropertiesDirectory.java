package org.snipsnap.snip.storage;

import org.snipsnap.api.config.Configuration;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/** A directory with a small file for each entry. */
class PropertiesDirectory {
  private static final String SUFFIX = ".properties";

  private final Configuration config;
  private final String name;

  PropertiesDirectory(Configuration config, String name) {
    this.config = config;
    this.name = name;
  }

  synchronized void store(String id, Properties values) {
    Path file = file(id);
    Path written = file.resolveSibling(id + ".new");
    try {
      Files.createDirectories(file.getParent());
      try (Writer out = Files.newBufferedWriter(written)) {
        values.store(out, null);
      }
      Files.move(written, file, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new UncheckedIOException("unable to store in " + name, e);
    }
  }

  /** @return null if there is no such entry */
  synchronized Properties load(String id) {
    Path file = file(id);
    if (!Files.isRegularFile(file)) {
      return null;
    }
    Properties values = new Properties();
    try (Reader in = Files.newBufferedReader(file)) {
      values.load(in);
    } catch (IOException e) {
      throw new UncheckedIOException("unable to load from " + name, e);
    }
    return values;
  }

  synchronized List<String> ids() {
    if (!Files.isDirectory(directory())) {
      return List.of();
    }
    try (Stream<Path> files = Files.list(directory())) {
      return files.map(file -> file.getFileName().toString()).filter(file -> file.endsWith(SUFFIX))
        .map(file -> file.substring(0, file.length() - SUFFIX.length())).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("unable to list " + name, e);
    }
  }

  synchronized void remove(String id) {
    try {
      Files.deleteIfExists(file(id));
    } catch (IOException e) {
      throw new UncheckedIOException("unable to remove from " + name, e);
    }
  }

  private Path directory() {
    return Path.of(config.getFileStore(), name);
  }

  private Path file(String id) {
    if (!id.matches("[0-9a-f]+")) {
      throw new IllegalArgumentException("not an id");
    }
    return directory().resolve(id + SUFFIX);
  }
}
