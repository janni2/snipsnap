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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Checksums, random keys and hexadecimal encoding.
 * @author Matthias L. Jugel
 * @version $Id$
 */
public class Digest {
  private static final SecureRandom RANDOM = new SecureRandom();

  /** SHA-1 checksum. Not suitable for passwords, see PasswordHash. */
  public static String getDigest(String s) {
    if (s == null) {
      return "";
    }
    try {
      return digestToHexString(MessageDigest.getInstance("SHA1").digest(s.getBytes()));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Create a key that cannot be guessed. */
  public static String createRandomKey() {
    byte[] key = new byte[16];
    RANDOM.nextBytes(key);
    return digestToHexString(key).toLowerCase();
  }

  /** Compare secrets without revealing through the time taken how much of them matches. */
  public static boolean equal(String a, String b) {
    return a != null && b != null
      && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Make a hexadecimal character string out of a byte array digest
   */
  public static String digestToHexString(byte[] digest) {
    byte b = 0;
    StringBuilder buffer = new StringBuilder();

    for (int i = 0; i < digest.length; ++i) {
      b = digest[i];
      int value = (b & 0x7F) + (b < 0 ? 128 : 0);
      buffer.append(value < 16 ? "0" : "");
      buffer.append(Integer.toHexString(value).toUpperCase());
    }
    return buffer.toString();
  }
}
