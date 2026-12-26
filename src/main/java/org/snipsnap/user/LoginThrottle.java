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

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Slows down guessing passwords. After some wrong passwords for a user from the same
 * address further attempts are refused for a while, even with the right password.
 * Other addresses are not affected, so nobody can easily lock out somebody else. A much
 * higher limit for all addresses together stops guessing from many of them.
 */
public class LoginThrottle {
  static final int LIMIT = 5;
  static final int LIMIT_ALL_ADDRESSES = 100;
  static final long FIRST_DELAY = 30 * 1000;
  static final long MAX_DELAY = 15 * 60 * 1000;
  static final long DELAY_ALL_ADDRESSES = 60 * 1000;
  private static final long FORGET_AFTER = 60 * 60 * 1000;
  private static final int MAX_ENTRIES = 10000;
  private static final int MAX_LOGIN_LENGTH = 100;

  private static class Failures {
    int count;
    long last;
    long blockedUntil;
    byte[] password;
  }

  private final Map<String, Failures> byAddress = new HashMap<>();
  private final Map<String, Failures> byLogin = new HashMap<>();
  private final byte[] salt = new byte[16];
  private final LongSupplier clock;

  public LoginThrottle() {
    this(System::currentTimeMillis);
  }

  LoginThrottle(LongSupplier clock) {
    this.clock = clock;
    new SecureRandom().nextBytes(salt);
  }

  public synchronized boolean isBlocked(String login, String address) {
    long now = clock.getAsLong();
    return isBlocked(byAddress.get(key(login, address)), now) || isBlocked(byLogin.get(key(login)), now);
  }

  /**
   * Has to be called before a password is checked.
   *
   * @return false if the password must not be checked
   */
  synchronized boolean start(String login, String address) {
    if (isBlocked(login, address)) {
      return false;
    }
    // when the delay is over only one of several simultaneous attempts is allowed
    block(byAddress.get(key(login, address)), LIMIT, FIRST_DELAY);
    block(byLogin.get(key(login)), LIMIT_ALL_ADDRESSES, DELAY_ALL_ADDRESSES);
    return true;
  }

  synchronized void succeeded(String login, String address) {
    byAddress.remove(key(login, address));
    byLogin.remove(key(login));
  }

  synchronized void failed(String login, String address, String password) {
    Failures failures = get(byAddress, key(login, address));
    byte[] hash = hash(password);
    // a feed reader or weblog client that still sends an old password does not guess
    if (Arrays.equals(hash, failures.password)) {
      failures.last = clock.getAsLong();
      return;
    }
    failures.password = hash;
    add(failures, LIMIT, FIRST_DELAY);
    add(get(byLogin, key(login)), LIMIT_ALL_ADDRESSES, DELAY_ALL_ADDRESSES);
  }

  private void add(Failures failures, int limit, long delay) {
    failures.count++;
    failures.last = clock.getAsLong();
    block(failures, limit, delay);
  }

  private void block(Failures failures, int limit, long delay) {
    if (failures != null && failures.count >= limit) {
      if (delay == FIRST_DELAY) {
        delay = Math.min(MAX_DELAY, FIRST_DELAY << Math.min(failures.count - limit, 10));
      }
      failures.blockedUntil = clock.getAsLong() + delay;
    }
  }

  private static boolean isBlocked(Failures failures, long now) {
    return failures != null && now < failures.blockedUntil;
  }

  private Failures get(Map<String, Failures> map, String key) {
    long now = clock.getAsLong();
    Failures failures = map.get(key);
    if (failures == null || now - failures.last > FORGET_AFTER) {
      if (map.size() >= MAX_ENTRIES) {
        map.values().removeIf(f -> now - f.last > FORGET_AFTER);
      }
      if (map.size() >= MAX_ENTRIES) {
        map.values().removeIf(f -> !isBlocked(f, now));
      }
      failures = new Failures();
      map.put(key, failures);
    }
    return failures;
  }

  private byte[] hash(String password) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(salt);
      return digest.digest(String.valueOf(password).getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String key(String login) {
    return login.length() > MAX_LOGIN_LENGTH ? login.substring(0, MAX_LOGIN_LENGTH) : login;
  }

  private static String key(String login, String address) {
    return network(address) + " " + key(login);
  }

  /** Everybody with IPv6 has a whole network (/64) of addresses. */
  private static String network(String address) {
    if (address == null || address.indexOf(':') < 0) {
      return String.valueOf(address);
    }
    try {
      // an address with a colon is never looked up in the DNS
      byte[] bytes = InetAddress.getByName(address).getAddress();
      return bytes.length == 16 ? Arrays.toString(Arrays.copyOf(bytes, 8)) : Arrays.toString(bytes);
    } catch (UnknownHostException e) {
      return address;
    }
  }
}
