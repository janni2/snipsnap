package org.snipsnap.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.HomePage;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.Digest;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.userdetails.AuthenticationUserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

import javax.naming.InvalidNameException;
import javax.naming.ldap.LdapName;
import javax.security.auth.x500.X500Principal;
import java.security.cert.X509Certificate;
import java.util.Map;

/**
 * Finds the user of a client certificate, Java has already checked that it can be trusted. The UID in its name is the
 * login, and a user is created for a new one.
 */
public class Certificates implements AuthenticationUserDetailsService<PreAuthenticatedAuthenticationToken> {
  private static final Logger LOG = LoggerFactory.getLogger(Certificates.class);

  private final ObjectProvider<AuthenticationService> authentication;
  private final ObjectProvider<UserManager> users;
  private final ObjectProvider<HomePage> homePage;

  public Certificates(ObjectProvider<AuthenticationService> authentication, ObjectProvider<UserManager> users,
                      ObjectProvider<HomePage> homePage) {
    this.authentication = authentication;
    this.users = users;
    this.homePage = homePage;
  }

  @Override
  public UserDetails loadUserDetails(PreAuthenticatedAuthenticationToken token) {
    String login = token.getName();
    User user = authentication.getObject().authenticate(login);
    if (user == null) {
      X500Principal owner = ((X509Certificate) token.getCredentials()).getSubjectX500Principal();
      // a password nobody knows, in case the authentication is switched to Cookie or Basic
      Application.get().setUser(users.getObject().create(login, Digest.createRandomKey(), getPart(owner, "emailAddress")));
      homePage.getObject().create(login);
      user = authentication.getObject().authenticate(login);
    }
    if (user == null) {
      throw new UsernameNotFoundException("unable to create a user for the certificate");
    }
    return new LoggedIn(user);
  }

  static String getLogin(X509Certificate certificate) {
    return getPart(certificate.getSubjectX500Principal(), "UID");
  }

  /** @return the first part of this type in a name like "C=SE, O=xx, OU=yy, CN=zz" or null */
  static String getPart(X500Principal owner, String type) {
    try {
      String name = owner.getName(X500Principal.RFC2253, Map.of("1.2.840.113549.1.9.1", "emailAddress"));
      return new LdapName(name).getRdns().reversed().stream()
        .filter(part -> part.getType().equalsIgnoreCase(type))
        .map(part -> part.getValue().toString()).findFirst().orElse(null);
    } catch (InvalidNameException e) {
      LOG.warn("the name in the certificate is not valid", e);
      return null;
    }
  }
}
