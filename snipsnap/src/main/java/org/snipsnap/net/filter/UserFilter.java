package org.snipsnap.net.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.user.User;
import org.snipsnap.security.LoggedIn;
import org.snipsnap.security.ProgramLogin;
import org.snipsnap.security.Visitors;
import org.snipsnap.user.CurrentUsers;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Tells the application who the user is, after Spring Security has found out, and what they ask for. */
public class UserFilter implements Filter {
  private final ObjectProvider<Visitors> visitors;
  private final ObjectProvider<ProgramLogin> logins;
  private final ObjectProvider<CurrentUsers> currentUsers;

  public UserFilter(BeanFactory components) {
    visitors = components.getBeanProvider(Visitors.class);
    logins = components.getBeanProvider(ProgramLogin.class);
    currentUsers = components.getBeanProvider(CurrentUsers.class);
  }

  @Override
  public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
    HttpServletRequest request = (HttpServletRequest) req;
    HttpServletResponse response = (HttpServletResponse) res;
    if (InitFilter.needsUser(request)) {
      Application app = Application.get();
      currentUsers.getObject().enter(getUser(request), request.getSession());

      String path = request.getServletPath();
      app.setParameters(getParameters(request, path, app.getConfiguration()));

      String requested = path + (request.getPathInfo() != null ? request.getPathInfo() : "");
      String target = request.getRequestURI().substring(request.getContextPath().length());
      if (!ReadGuard.check(request, response, requested, target, logins)) {
        return;
      }
    }
    chain.doFilter(request, response);
  }

  private User getUser(HttpServletRequest request) {
    Authentication login = SecurityContextHolder.getContext().getAuthentication();
    return login != null && login.getPrincipal() instanceof LoggedIn user ? user.getUser() : visitors.getObject().get(request);
  }

  /** What macros and pages can ask for. */
  private static Map<String, Object> getParameters(HttpServletRequest request, String path, Configuration config) {
    Map<String, Object> parameters = new HashMap<>();
    request.getParameterMap().forEach((name, values) -> parameters.put(name, values[0]));
    String uri = (String) request.getAttribute("URI");
    if (null == uri) {
      uri = (path != null ? path : "") + (request.getPathInfo() != null ? request.getPathInfo() : "");
    }
    parameters.put("URI", config.getUrl(uri));
    parameters.put("request", request);
    return parameters;
  }
}
