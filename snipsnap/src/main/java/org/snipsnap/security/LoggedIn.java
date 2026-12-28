package org.snipsnap.security;

import org.snipsnap.api.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** The user of a session, as Spring Security knows them. What they may do is decided by the roles of the user. */
public class LoggedIn implements UserDetails {
  private transient volatile User user;

  public LoggedIn(User user) {
    this.user = user;
  }

  public User getUser() {
    return user;
  }

  void setUser(User user) {
    this.user = user;
  }

  @Override
  public String getUsername() {
    return user.getLogin();
  }

  @Override
  public String getPassword() {
    return user.getPasswd();
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return List.of();
  }
}
