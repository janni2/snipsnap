package org.snipsnap.test.security;

import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;

public class AllSecurityTests extends TestCase {
  public static Test suite() {
    TestSuite s = new TestSuite();
    s.addTestSuite(PasswordTest.class);
    s.addTestSuite(LoginTokenTest.class);
    s.addTestSuite(SafeInputTest.class);
    return s;
  }
}
