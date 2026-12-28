package org.snipsnap.security;

import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The keys of all users. A key looks like <code>snip_id_secret</code>. The secret is long and random, so nobody can guess
 * it, and a fast hash is enough to store it.
 */
public class AccessKeys {
  private static final Pattern KEY = Pattern.compile("snip_([0-9a-f]{16})_([0-9a-f]{64})");
  private static final int MAX_NAME = 100;
  private static final SecureRandom RANDOM = new SecureRandom();

  private final AccessKeyStorage storage;
  private final UserStorage users;

  public AccessKeys(AccessKeyStorage storage, UserStorage users) {
    this.storage = storage;
    this.users = users;
  }

  public static boolean isKey(String text) {
    return text != null && KEY.matcher(text).matches();
  }

  /**
   * @param days how long the key is good for, 0 for ever
   * @return the key, which cannot be shown again
   */
  public String create(User user, String name, AccessKey.Purpose purpose, boolean write, int days) {
    String id = random(8);
    String secret = random(32);
    String label = name.strip();
    LocalDate today = LocalDate.now();
    storage.create(new AccessKey(id, user.getLogin(), label.length() > MAX_NAME ? label.substring(0, MAX_NAME) : label, hash(secret),
      purpose, write, today, days == 0 ? null : today.plusDays(days), null));
    return "snip_" + id + "_" + secret;
  }

  /**
   * @param login who the program says it is, null if it only has the key
   * @return the user of the key, who may change nothing if the key is only for reading, or null if the key is not good for this
   */
  public User authenticate(String login, String text, AccessKey.Purpose purpose) {
    Matcher parts = KEY.matcher(text);
    AccessKey key = parts.matches() ? storage.load(parts.group(1)) : null;
    LocalDate today = LocalDate.now();
    if (key == null || !MessageDigest.isEqual(bytes(key.hash()), bytes(hash(parts.group(2))))
      || key.purpose() != purpose || key.isExpired(today) || login != null && !login.equals(key.login())) {
      return null;
    }
    User user = users.storageLoad(key.login());
    if (user == null) {
      return null;
    }
    if (!today.equals(key.lastUsed())) {
      storage.setLastUsed(key.id(), today);
    }
    user.setReadOnly(!key.write());
    return user;
  }

  public List<AccessKey> getAll(User user) {
    return storage.loadAll(user.getLogin());
  }

  /** Nobody can remove the keys of somebody else. */
  public void remove(User user, String id) {
    getAll(user).stream().filter(key -> key.id().equals(id)).forEach(key -> storage.remove(key.id()));
  }

  private static String random(int length) {
    byte[] bytes = new byte[length];
    RANDOM.nextBytes(bytes);
    return HexFormat.of().formatHex(bytes);
  }

  private static byte[] bytes(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  private static String hash(String secret) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes(secret)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Java has to know SHA-256", e);
    }
  }
}
