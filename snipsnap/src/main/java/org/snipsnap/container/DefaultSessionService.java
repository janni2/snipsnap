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

package org.snipsnap.container;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snipsnap.user.LoginToken;
import org.snipsnap.snip.HomePage;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.Digest;
import org.snipsnap.user.UserManager;
import org.snipsnap.user.BasicLogin;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.storage.UserStorage;
import org.snipsnap.api.user.User;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.StringReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.security.cert.X509Certificate;
import javax.naming.InvalidNameException;
import javax.naming.ldap.LdapName;
import javax.security.auth.x500.X500Principal;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

public class DefaultSessionService implements SessionService {
  private static final Logger LOG = LoggerFactory.getLogger(DefaultSessionService.class);

  private final static String COOKIE_NAME = "SnipSnapUser";
  private final static String ATT_USER = "user";
  private final static int SECONDS_VALID = 60 * 60 * 24 * 30;
  private final static int HTTP_UNAUTHORIZED = 401;


  private Map<String, User> robots = new HashMap<>();
  private Map<String, String> robotIds = new HashMap<>();

  private UserStorage storage;
  private AuthenticationService authService;
  private final UserManager users;
  private final HomePage homePage;

  public DefaultSessionService(SnipSpace space, UserStorage storage, AuthenticationService authService,
                               UserManager users, HomePage homePage) {
    this.storage = storage;
    this.authService = authService;
    this.users = users;
    this.homePage = homePage;

    try {
      Snip robots = space.load(Configuration.SNIPSNAP_CONFIG_ROBOTS);
      if (robots != null) {
        BufferedReader crawler = new BufferedReader(new StringReader(robots.getContent()));
        String line;
        int ln = 0;
        while ((line = crawler.readLine()) != null) {
          ln++;
          if (line.length() > 0 && !line.startsWith("#")) {
            try {
              String id = line.substring(0, line.indexOf(' '));
              String url = line.substring(line.indexOf(' ') + 1);
              if (url.indexOf("IGNORE") != -1) {
                robotIds.put(id, "IGNORE");
              } else {
                robotIds.put(id, url);
              }
            } catch (Exception e) {
              LOG.warn("{} line {}: syntax error", Configuration.SNIPSNAP_CONFIG_ROBOTS, ln, e);
            }
          }
        }
      }
    } catch (Exception e) {
      LOG.warn("unable to read {}", Configuration.SNIPSNAP_CONFIG_ROBOTS, e);
    }
  }

  public void setUser(HttpServletRequest request, HttpServletResponse response, User user) {
    HttpSession session = request.getSession();
    session.setAttribute(ATT_USER, user);
    setCookie(request, response, user);
  }

  /**
   * Get user from session or cookie.
   */
  public User getUser(HttpServletRequest request, HttpServletResponse response) {
    HttpSession session = request.getSession();
    User user = refresh((User) session.getAttribute(ATT_USER));
    if (user != null) {
      session.setAttribute(ATT_USER, user);
    }

    if (null == user) {
      if ("Cookie".equals(Application.get().getConfiguration().getAuth())) {
        Cookie cookie = getCookie(request, COOKIE_NAME);
        if (cookie != null) {
          long now = System.currentTimeMillis();
          String login = LoginToken.getLogin(cookie.getValue(), now);
          user = login != null ? storage.storageLoad(login) : null;
          if (LoginToken.isValid(cookie.getValue(), user, now)) {
            user = authService.authenticate(login);
            if (null != user) {
              setCookie(request, response, user);
            }
          } else {
            LOG.info("invalid or expired login cookie");
            user = null;
          }
        }
      } else if ("Basic".equals(Application.get().getConfiguration().getAuth())) {
        // make sure the user is authorized
        BasicLogin login = BasicLogin.of(request.getHeader("Authorization"));
        user = login == null ? null : authService.authenticate(login.login(), login.password());
        if (user == null) {
          response.setHeader("WWW-Authenticate", "Basic realm=\"" + Application.get().getConfiguration().getName() + "\"");
          response.setStatus(HTTP_UNAUTHORIZED);
          return null;
        }
      } else if ("Certificate".equals(Application.get().getConfiguration().getAuth())) {
        // Part for authenticating users with X509Certificates. If the user have a trusted client certificate
        // he can get access to the server. Since the certificate is trusted already, by java/jsse, we don't
        // have to verify it here.
        // If the CA puts the users uid in the DN we can use that as login.

        // Check if we have a user in the certificate authentication
        X509Certificate[] certs = (X509Certificate[]) request.getAttribute("jakarta.servlet.request.X509Certificate");
        if (certs != null) {
          X509Certificate clientCert = certs[0];
          if (clientCert != null) {
            // the uid is the name of the user
            X500Principal owner = clientCert.getSubjectX500Principal();
            String uid = getPart(owner, "UID");
            String email = getPart(owner, "emailAddress");
            // Create users home page if it does not exist
            user = authService.authenticate(uid);
            // create a user and home page for new logins
            if (null == user) {
              // a password nobody knows, in case the authentication is switched to Cookie or Basic
              user = users.create(uid, Digest.createRandomKey(), email);
              Application.get().setUser(user, session);
              homePage.create(uid);
              user = authService.authenticate(uid);
            }
          }
        }
      }

      if (null == user) {
        String agent = request.getHeader("User-Agent");
        Iterator<String> it = robotIds.keySet().iterator();
        while (agent != null && user == null && it.hasNext()) {
          String key = it.next();
          if (agent.toLowerCase().indexOf(key.toLowerCase()) != -1) {
            user = robots.get(key);
            if (null == user) {
              user = new User(key, key, robotIds.get(key));
              user.setNonUser(true);
              robots.put(key, user);
            }
            break;
          }
        }

        if (user != null) {
          LOG.debug("found robot: {}", user);
        } else {
          LOG.debug("User agent of unknown user: '{}'", agent);
          user = new User("Guest", "Guest", "");
          user.setGuest(true);
        }
        removeCookie(request, response);
      }
      session.setAttribute(ATT_USER, user);
    }
    return user;
  }

  /**
   * The session has the user of the login. An administrator may have changed or removed them since then, and a new
   * password ends all sessions that began with the old one.
   *
   * @return the user as they are now or null if the login does not count anymore
   */
  User refresh(User user) {
    if (!authService.isAuthenticated(user)) {
      return user;
    }
    User current = users.load(user.getLogin());
    if (current == null || !Objects.equals(current.getPasswd(), user.getPasswd())) {
      LOG.info("ended a session, the user is gone or has a new password");
      return null;
    }
    current.setLastAccess(user.getLastAccess());
    current.setLastLogout(user.getLastLogout());
    return current;
  }

  /**
   * Set the login cookie, see LoginToken.
   */
  public void setCookie(HttpServletRequest request, HttpServletResponse response, User user) {
    String token = LoginToken.create(user, System.currentTimeMillis() + SECONDS_VALID * 1000L);
    // written by hand because the Cookie class of the servlet API knows neither HttpOnly nor SameSite
    response.addHeader("Set-Cookie", COOKIE_NAME + "=" + token + "; Max-Age=" + SECONDS_VALID
      + "; Path=" + getCookiePath() + "; HttpOnly; SameSite=Lax" + (request.isSecure() ? "; Secure" : ""));
  }


  public void removeCookie(HttpServletRequest request, HttpServletResponse response) {
    Cookie cookie = getCookie(request, COOKIE_NAME);
    if (cookie != null) {
      cookie.setPath(getCookiePath());
      cookie.setMaxAge(0);
      response.addCookie(cookie);
    }
  }

  private String getCookiePath() {
    String path;
    Configuration config = Application.get().getConfiguration();
    try {
      path = new URL(config.getUrl()).getPath();
      if (path == null || path.length() == 0) {
        path = "/";
      }
    } catch (MalformedURLException e) {
      LOG.warn("Malformed URL: {}", Application.get().getConfiguration().getUrl(), e);
      path = "/";
    }
    return path;
  }

  /**
   * Helper method for getUser to extract user from request/cookie/session
   *
   * @param request
   * @param name
   * @return the cookie
   */
  public Cookie getCookie(HttpServletRequest request, String name) {
    Cookie cookies[] = request.getCookies();
    for (int i = 0; cookies != null && i < cookies.length; i++) {
      if (cookies[i].getName().equals(name)) {
        return cookies[i];
      }
    }
    return null;
  }

  /**
   * Gets a specified part of a DN. Specifically the first occurrence it the DN contains several
   * instances of a part (i.e. cn=x, cn=y returns x).
   *
   * @param dn     String containing DN, The DN string has the format "C=SE, O=xx, OU=yy, CN=zz".
   * @param dnpart String specifying which part of the DN to get, should be "CN" or "OU" etc.
   * @return String containing dnpart or null if dnpart is not present
   */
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
