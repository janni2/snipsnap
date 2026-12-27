package org.snipsnap.net.filter;

import jakarta.servlet.http.HttpServletRequest;
import java.net.MalformedURLException;
import java.net.URL;
import org.snipsnap.api.config.Configuration;

/** The address of the wiki as the browser sees it. */
public final class RequestAddress {
  private RequestAddress() {
  }

  /**
   * A proxy tells the host and port of the original request, but neither the protocol
   * nor the path. These have to be configured.
   *
   * @param prefix the prefix of the wiki, "/" or null for the first one
   */
  public static URL of(HttpServletRequest request, Configuration config, String prefix) throws MalformedURLException {
    String forwardedHost = request.getHeader("X-Forwarded-Host");
    if (forwardedHost != null) {
      String protocol = config.get(Configuration.APP_REAL_PROTOCOL, "http");
      String path = config.get(Configuration.APP_REAL_PATH, "");
      int colon = forwardedHost.indexOf(':');
      if (colon == -1) {
        return new URL(protocol, forwardedHost, path);
      }
      int port = Integer.parseInt(forwardedHost.substring(colon + 1));
      return new URL(protocol, forwardedHost.substring(0, colon), port, path);
    }

    String protocol = new URL(request.getRequestURL().toString()).getProtocol();
    String path = request.getContextPath() + (null == prefix || "/".equals(prefix) ? "" : prefix);
    int port = request.getServerPort();
    return new URL(protocol, request.getServerName(), port == 80 ? -1 : port, path);
  }
}
