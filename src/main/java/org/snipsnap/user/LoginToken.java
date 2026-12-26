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

import org.snipsnap.api.user.User;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * The value of the "remember me" cookie: <code>login:expiry:signature</code>, hex encoded login.
 * It is signed with the stored password hash of the user, so changing the
 * password invalidates all cookies and nothing has to be kept on the server.
 */
public class LoginToken {
  public static String create(User user, long expires) {
    return Digest.digestToHexString(user.getLogin().getBytes(StandardCharsets.UTF_8)) + ":" + expires + ":" + sign(user, expires);
  }

  /** @return the login the token claims to be for or null if the token is malformed or expired */
  public static String getLogin(String token, long now) {
    if (token == null || !token.matches("([0-9A-F]{2})+:[0-9]{1,18}:[0-9A-F]{64}")) {
      return null;
    }
    String[] parts = token.split(":");
    if (Long.parseLong(parts[1]) < now) {
      return null;
    }
    byte[] login = new byte[parts[0].length() / 2];
    for (int i = 0; i < login.length; i++) {
      login[i] = (byte) Integer.parseInt(parts[0].substring(2 * i, 2 * i + 2), 16);
    }
    return new String(login, StandardCharsets.UTF_8);
  }

  public static boolean isValid(String token, User user, long now) {
    return user != null && user.getLogin().equals(getLogin(token, now))
      && Digest.equal(sign(user, Long.parseLong(token.split(":")[1])), token.split(":")[2]);
  }

  private static String sign(User user, long expires) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(user.getPasswd().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      String data = expires + "\n" + user.getApplication() + "\n" + user.getLogin();
      return Digest.digestToHexString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("unable to sign login token", e);
    }
  }
}
