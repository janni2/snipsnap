/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
package org.snipsnap.user;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Salted password hashes (PBKDF2). Hashes look like <code>pbkdf2$iterations$salt$hash</code>.
 * The unsalted SHA-1 hashes of older installations are still accepted by
 * {@link #matches} and reported by {@link #needsUpgrade} so that they can be
 * replaced on the next login.
 */
public class PasswordHash {
  private static final String PREFIX = "pbkdf2";
  private static final int ITERATIONS = 600000;
  private static final int SALT_BYTES = 16;
  private static final int HASH_BITS = 256;
  private static final SecureRandom RANDOM = new SecureRandom();

  public static String create(String password) {
    byte[] salt = new byte[SALT_BYTES];
    RANDOM.nextBytes(salt);
    return PREFIX + "$" + ITERATIONS + "$" + Digest.digestToHexString(salt) + "$"
      + Digest.digestToHexString(derive(password, salt, ITERATIONS));
  }

  public static boolean matches(String password, String stored) {
    if (password == null || !isHash(stored)) {
      return false;
    }
    if (needsUpgrade(stored)) {
      return Digest.equal(stored, Digest.getDigest(password));
    }
    String[] parts = stored.split("\\$");
    byte[] actual = derive(password, fromHex(parts[2]), Integer.parseInt(parts[1]));
    return MessageDigest.isEqual(fromHex(parts[3]), actual);
  }

  /** Is this a stored hash, in either format, and not a plain text password? */
  public static boolean isHash(String value) {
    return value != null
      && (value.matches(PREFIX + "\\$[0-9]{1,8}\\$([0-9A-F]{2})+\\$([0-9A-F]{2})+") || needsUpgrade(value));
  }

  public static boolean needsUpgrade(String stored) {
    return stored.matches("[0-9A-F]{40}");
  }

  private static byte[] derive(String password, byte[] salt, int iterations) {
    PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
    try {
      return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("password hashing is not available", e);
    } finally {
      spec.clearPassword();
    }
  }

  private static byte[] fromHex(String hex) {
    byte[] bytes = new byte[hex.length() / 2];
    for (int i = 0; i < bytes.length; i++) {
      bytes[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
    }
    return bytes;
  }
}
