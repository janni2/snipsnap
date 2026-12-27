package org.snipsnap.net.filter;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.net.MalformedURLException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.config.Configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestAddressTest {
  private static final Map<String, String> CONFIG =
    Map.of(Configuration.APP_REAL_PROTOCOL, "https", Configuration.APP_REAL_PATH, "/wiki");

  @Test
  void firstWikiHasNoPrefix() throws Exception {
    assertEquals("http://localhost:8668", address(8668, null, "/"));
    assertEquals("http://localhost:8668", address(8668, null, null));
  }

  @Test
  void prefixIsPartOfTheAddress() throws Exception {
    assertEquals("http://localhost:8668/second", address(8668, null, "/second"));
  }

  @Test
  void usualPortIsLeftOut() throws Exception {
    assertEquals("http://localhost", address(80, null, "/"));
  }

  @Test
  void proxyTellsHostAndPort() throws Exception {
    assertEquals("https://wiki.example.org/wiki", address(8668, "wiki.example.org", "/"));
    assertEquals("https://wiki.example.org:8443/wiki", address(8668, "wiki.example.org:8443", "/"));
  }

  private static String address(int port, String forwardedHost, String prefix) throws MalformedURLException {
    HttpServletRequest request = fake(HttpServletRequest.class, Map.of(
      "getRequestURL", new StringBuffer("http://localhost/space/start"), "getServerName", "localhost",
      "getServerPort", port, "getContextPath", ""), forwardedHost);
    return RequestAddress.of(request, fake(Configuration.class, Map.of(), null), prefix).toExternalForm();
  }

  private static <T> T fake(Class<T> type, Map<String, Object> answers, String header) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
      switch (method.getName()) {
        case "getHeader" -> header;
        case "get" -> CONFIG.get((String) args[0]);
        default -> answers.get(method.getName());
      }));
  }
}
