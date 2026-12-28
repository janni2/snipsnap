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
package org.snipsnap.net.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.MappingMatch;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * Protects against requests forged by other web sites: everything but GET and
 * HEAD has to come from a page of this server. Servlets must not change
 * anything on GET, see {@link #isPost}.
 */
public class RequestGuard implements Filter {
  public void init(FilterConfig config) {
  }

  public void destroy() {
  }

  public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
    HttpServletRequest request = withoutDoubleSlash((HttpServletRequest) req);
    HttpServletResponse response = (HttpServletResponse) res;
    response.setHeader("X-Content-Type-Options", "nosniff");
    response.setHeader("X-Frame-Options", "SAMEORIGIN");

    if (isDisguised(request)) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }

    // XML-RPC clients are no browsers and send their credentials with each call
    boolean rpc = request.getServletPath() != null && request.getServletPath().startsWith("/RPC2");
    if (!isSafeMethod(request.getMethod()) && !rpc && !isSameOrigin(request)) {
      response.sendError(HttpServletResponse.SC_FORBIDDEN, "Request from a different web site refused.");
      return;
    }
    chain.doFilter(request, response);
  }

  /** Links have two slashes if somebody has entered "/" as the path of a proxy in the setup. */
  private static HttpServletRequest withoutDoubleSlash(HttpServletRequest request) {
    if (!request.getRequestURI().startsWith("//")) {
      return request;
    }
    String uri = request.getRequestURI().replaceFirst("^/+", "/");
    return new HttpServletRequestWrapper(request) {
      @Override
      public String getRequestURI() {
        return uri;
      }
    };
  }

  /**
   * The server also understands /x/../space/start or /%73pace/start. Browsers never send that, and Spring Security would
   * fail with an error, because the address does not begin with the path of the servlet.
   */
  private static boolean isDisguised(HttpServletRequest request) {
    return request.getHttpServletMapping().getMappingMatch() == MappingMatch.PATH
      && !request.getRequestURI().startsWith(request.getContextPath() + request.getServletPath());
  }

  /** To be used by servlets before changing anything; answers the request if it is no POST. */
  public static boolean isPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    if ("POST".equals(request.getMethod())) {
      return true;
    }
    response.setHeader("Allow", "POST");
    response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    return false;
  }

  /**
   * @param target   where the client wants to go, usually a "referer" parameter
   * @param fallback used if the target is missing or on a different server
   */
  public static String localTarget(HttpServletRequest request, String target, String fallback) {
    if (target == null || target.length() == 0) {
      return fallback;
    }
    try {
      URI uri = new URI(target);
      boolean http = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
      return http && isOwnHost(request, uri) ? target : fallback;
    } catch (URISyntaxException e) {
      return fallback;
    }
  }

  private static boolean isSafeMethod(String method) {
    return "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);
  }

  private static boolean isSameOrigin(HttpServletRequest request) {
    String source = request.getHeader("Origin");
    if (source == null) {
      source = request.getHeader("Referer");
    }
    if (source == null) {
      // browsers always send an Origin with cross-site POSTs, so this is some other client
      return true;
    }
    try {
      return isOwnHost(request, new URI(source));
    } catch (URISyntaxException e) {
      return false;
    }
  }

  private static boolean isOwnHost(HttpServletRequest request, URI uri) {
    String authority = uri.getRawAuthority();
    if (authority == null) {
      return false;
    }
    return authority.equalsIgnoreCase(request.getHeader("Host"))
      || authority.equalsIgnoreCase(request.getHeader("X-Forwarded-Host"));
  }
}
