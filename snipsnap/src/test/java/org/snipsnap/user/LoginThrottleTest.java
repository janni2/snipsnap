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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LoginThrottleTest {
  private static final String HOME = "192.0.2.1";
  private long now = 1000000;
  private final LoginThrottle throttle = new LoginThrottle(() -> now);
  private int guesses = 0;

  private void guess(String login, String address, int times) {
    for (int i = 0; i < times; i++) {
      throttle.failed(login, address, "guess" + guesses++);
    }
  }

  @Test
  public void testBlocksAfterWrongPasswords() {
    guess("alice", HOME, LoginThrottle.LIMIT - 1);
    assertTrue(throttle.start("alice", HOME));
    guess("alice", HOME, 1);
    assertFalse(throttle.start("alice", HOME));
    assertTrue(throttle.start("bob", HOME), "other user");
    assertTrue(throttle.start("alice", "192.0.2.2"), "other address");
  }

  @Test
  public void testDelayGrows() {
    guess("alice", HOME, LoginThrottle.LIMIT);
    now += LoginThrottle.FIRST_DELAY;
    assertTrue(throttle.start("alice", HOME));
    guess("alice", HOME, 1);
    now += LoginThrottle.FIRST_DELAY;
    assertFalse(throttle.start("alice", HOME));
    now += LoginThrottle.FIRST_DELAY;
    assertTrue(throttle.start("alice", HOME));
    guess("alice", HOME, 50);
    now += LoginThrottle.MAX_DELAY;
    assertTrue(throttle.start("alice", HOME));
  }

  @Test
  public void testOnlyOneAttemptAfterTheDelay() {
    guess("alice", HOME, LoginThrottle.LIMIT);
    now += LoginThrottle.FIRST_DELAY;
    assertTrue(throttle.start("alice", HOME));
    assertFalse(throttle.start("alice", HOME));
  }

  @Test
  public void testSuccessForgetsFailures() {
    guess("alice", HOME, LoginThrottle.LIMIT - 1);
    throttle.succeeded("alice", HOME);
    guess("alice", HOME, LoginThrottle.LIMIT - 1);
    assertTrue(throttle.start("alice", HOME));
  }

  @Test
  public void testSamePasswordIsNoGuess() {
    for (int i = 0; i < 50; i++) {
      throttle.failed("alice", HOME, "old password");
    }
    assertTrue(throttle.start("alice", HOME));
  }

  @Test
  public void testManyAddresses() {
    for (int i = 0; i < LoginThrottle.LIMIT_ALL_ADDRESSES; i++) {
      guess("alice", "192.0.2." + i, 1);
    }
    assertFalse(throttle.start("alice", "198.51.100.1"));
    assertTrue(throttle.start("bob", "198.51.100.1"));
    now += LoginThrottle.DELAY_ALL_ADDRESSES;
    assertTrue(throttle.start("alice", "198.51.100.1"));
  }

  @Test
  public void testNetworkOfIPv6CountsAsOneAddress() {
    for (int i = 0; i < LoginThrottle.LIMIT; i++) {
      guess("alice", "2001:db8:0:1::" + i, 1);
    }
    assertFalse(throttle.start("alice", "2001:db8:0:1::ffff"));
    assertTrue(throttle.start("alice", "2001:db8:0:2::1"));
  }

  @Test
  public void testManyNamesDoNotFillTheMemoryOrUnblock() {
    guess("alice", HOME, LoginThrottle.LIMIT);
    for (int i = 0; i < 25000; i++) {
      guess("user" + i, HOME, 1);
    }
    assertFalse(throttle.start("alice", HOME));
  }
}
