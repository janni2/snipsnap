package org.snipsnap.security;

import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.user.User;
import org.snipsnap.net.filter.InitFilter;
import org.snipsnap.snip.HomePage;
import org.snipsnap.user.AuthenticationService;
import org.snipsnap.user.UserManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.preauth.x509.X509AuthenticationFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.List;

/**
 * How users prove who they are. An administrator chooses one of three ways in the setup, and each has its own chain of
 * filters. What users may do is not decided here but by {@link Permission} and the
 * {@link org.snipsnap.net.filter.ReadGuard}, requests of other web sites are refused by the
 * {@link org.snipsnap.net.filter.RequestGuard}.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {
  /** Names of pages may contain nearly every character, and nothing depends on patterns for addresses. */
  @Bean
  HttpFirewall firewall() {
    StrictHttpFirewall firewall = new StrictHttpFirewall();
    firewall.setAllowSemicolon(true);
    firewall.setAllowBackSlash(true);
    firewall.setAllowUrlEncodedPercent(true);
    firewall.setAllowUrlEncodedPeriod(true);
    firewall.setAllowUrlEncodedSlash(true);
    firewall.setAllowUrlEncodedDoubleSlash(true);
    firewall.setAllowedHeaderValues(value -> true);
    firewall.setUnsafeAllowAnyHttpMethod(true);
    return firewall;
  }

  @Bean
  SecurityContextRepository sessionUsers(ObjectProvider<UserManager> users) {
    return new SessionUsers(users);
  }

  @Bean
  RememberMe rememberMe(ObjectProvider<UserManager> users, ObjectProvider<AuthenticationService> authentication,
                        org.snipsnap.api.config.Configuration settings) {
    return new RememberMe(users, authentication, settings);
  }

  /** Checks passwords like the login page, which slows down guessing. */
  @Bean
  AuthenticationProvider passwords(ObjectProvider<AuthenticationService> authentication) {
    return new AuthenticationProvider() {
      @Override
      public Authentication authenticate(Authentication login) {
        User user = authentication.getObject().authenticate(login.getName(), String.valueOf(login.getCredentials()));
        if (user == null) {
          throw new BadCredentialsException("wrong login or password");
        }
        return UsernamePasswordAuthenticationToken.authenticated(new LoggedIn(user), null, List.of());
      }

      @Override
      public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
      }
    };
  }

  /** A login page and a cookie, this is the usual way. Whoever has none is a guest. */
  @Bean
  @Order(3)
  SecurityFilterChain cookie(HttpSecurity http, SecurityContextRepository sessions, RememberMe rememberMe) throws Exception {
    return prepare(http, InitFilter::needsUser, sessions).rememberMe(login -> login.rememberMeServices(rememberMe)).build();
  }

  /** The browser asks for the password, and there are no guests. */
  @Bean
  @Order(1)
  SecurityFilterChain basic(HttpSecurity http, SecurityContextRepository sessions, org.snipsnap.api.config.Configuration settings) throws Exception {
    AuthenticationEntryPoint askForPassword = (request, response, problem) -> {
      response.setHeader("WWW-Authenticate", "Basic realm=\"" + settings.getName() + "\"");
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    };
    return prepare(http, setting(settings, "Basic"), sessions)
      .httpBasic(login -> login.authenticationEntryPoint(askForPassword).securityContextRepository(sessions))
      .exceptionHandling(problems -> problems.authenticationEntryPoint(askForPassword))
      .authorizeHttpRequests(requests -> requests.anyRequest().authenticated()).build();
  }

  /** The browser has a certificate. Whoever has none is a guest. */
  @Bean
  @Order(2)
  SecurityFilterChain certificate(HttpSecurity http, SecurityContextRepository sessions,
                                  ObjectProvider<AuthenticationService> authentication, ObjectProvider<UserManager> users,
                                  ObjectProvider<HomePage> homePage, org.snipsnap.api.config.Configuration settings) throws Exception {
    return prepare(http, setting(settings, "Certificate"), sessions).x509(login -> login
      .x509PrincipalExtractor(Certificates::getLogin)
      .authenticationUserDetailsService(new Certificates(authentication, users, homePage))
      .withObjectPostProcessor(new ObjectPostProcessor<X509AuthenticationFilter>() {
        @Override
        public <T extends X509AuthenticationFilter> T postProcess(T filter) {
          filter.setSecurityContextRepository(sessions);
          return filter;
        }
      })).build();
  }

  /** The setting can change while the server is running. */
  private static RequestMatcher setting(org.snipsnap.api.config.Configuration settings, String auth) {
    return request -> InitFilter.needsUser(request) && auth.equals(settings.getAuth());
  }

  /** Switches off what SnipSnap does itself. */
  private static HttpSecurity prepare(HttpSecurity http, RequestMatcher chosen, SecurityContextRepository sessions) throws Exception {
    return http.securityMatcher(chosen)
      .securityContext(context -> context.securityContextRepository(sessions))
      .csrf(AbstractHttpConfigurer::disable)
      .headers(AbstractHttpConfigurer::disable)
      .logout(AbstractHttpConfigurer::disable)
      .requestCache(AbstractHttpConfigurer::disable)
      .anonymous(AbstractHttpConfigurer::disable)
      .servletApi(AbstractHttpConfigurer::disable);
  }
}
