package org.snipsnap.xmlrpc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayInputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Hashtable;
import java.util.List;
import java.util.Vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class XmlRpcTest {
  private final XmlRpcServer server = new XmlRpcServer();

  @BeforeEach
  protected void setUp() {
    server.addHandler(new Handler());
    server.addHandler(new Secret());
  }

  @Test
  public void testAllTypesAreKept() throws Exception {
    Hashtable<String, Object> struct = new Hashtable<>();
    struct.put("text <&>", " \u00e4\u20ac \ud83d\ude00 ]]>\r\n");
    struct.put("int", -3);
    struct.put("flag", true);
    struct.put("double", 1.5);
    struct.put("date", new Date(1000));
    struct.put("array", new Vector<Object>(List.of("", false, new Vector<>())));

    assertEquals(struct, call("test.echo", struct));
    assertEquals("hallo", new String((byte[]) call("test.echo", "hallo".getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
  }

  @Test
  public void testAnswerLooksAsBefore() {
    assertEquals("<?xml version=\"1.0\"?><methodResponse><params><param><value>&#60;&#228;&#62;</value></param></params></methodResponse>",
        post("<methodCall><methodName>test.quote</methodName><params><param><value>\u00e4</value></param></params></methodCall>"));
  }

  @Test
  public void testParametersChooseTheMethod() throws Exception {
    assertEquals("4 true", call("test.add", 4, true));
    assertEquals("text", call("test.add", "text"));
    assertFault(0, "unknown method", "test.add", 4);
  }

  @Test
  public void testErrors() {
    assertFault(7, "no & <way>", "test.fail");
    assertFault(0, "boom", "test.boom");
    assertFault(0, "null", "test.nothing");
    assertFault(0, "unknown method", "test.missing");
    assertFault(0, "unknown method", "test.getClass");
    assertFault(0, "unknown method", "other.echo", "x");
    assertFault(0, "unknown method", "nodot");
  }

  @Test
  public void testBrokenRequests() {
    String deep = "<value><array><data>".repeat(5000) + "</data></array></value>".repeat(5000);
    for (String xml : List.of("", "no xml", "<x/>", "<methodCall/>",
        "<methodCall><methodName>test.add</methodName><params><param><value><int>x</int></value></param></params></methodCall>",
        "<methodCall><methodName>test.echo</methodName><params><param/></params></methodCall>",
        "<methodCall><methodName>test.echo</methodName><params><param>" + deep + "</param></params></methodCall>",
        "<!DOCTYPE m [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><methodCall><methodName>test.quote</methodName>"
            + "<params><param><value>&e;</value></param></params></methodCall>")) {
      String answer = post(xml);
      assertTrue(answer.contains("<fault>"), answer);
    }
  }

  @Test
  public void testLoginIsNeeded() {
    String request = "<methodCall><methodName>secret.get</methodName></methodCall>";
    assertTrue(new String(server.execute(stream(request), "admin", "wrong")).contains("<fault>"));
    assertTrue(new String(server.execute(stream(request), null, null)).contains("<fault>"));
    assertTrue(new String(server.execute(stream(request), "admin", "right")).contains("<value>treasure</value>"));
  }

  @Test
  public void testHandlerWithLoginTakesNumbers() throws Exception {
    byte[] request = XmlRpcCodec.writeCall("secret.twice", List.of(21));
    byte[] answer = server.execute(new ByteArrayInputStream(request), "admin", "right");
    assertEquals(42, XmlRpcCodec.readResponse(new ByteArrayInputStream(answer)));
  }

  @Test
  public void testClient() throws Exception {
    HttpServer http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    http.createContext("/RPC2", exchange -> {
      byte[] answer = server.execute(exchange.getRequestBody(), "", "");
      exchange.sendResponseHeaders(200, answer.length);
      exchange.getResponseBody().write(answer);
      exchange.close();
    });
    http.start();
    try {
      XmlRpcClient client = new XmlRpcClient("http://127.0.0.1:" + http.getAddress().getPort() + "/RPC2");
      assertEquals("4 false", client.execute("test.add", List.of(4, false)));
      try {
        client.execute("test.fail", List.of());
        fail("an error is expected");
      } catch (XmlRpcException e) {
        assertEquals(7, e.getCode());
      }
    } finally {
      http.stop(0);
    }
  }

  private Object call(String method, Object... params) throws XmlRpcException {
    ByteArrayInputStream request = new ByteArrayInputStream(XmlRpcCodec.writeCall(method, List.of(params)));
    return XmlRpcCodec.readResponse(new ByteArrayInputStream(server.execute(request, "", "")));
  }

  private void assertFault(int code, String message, String method, Object... params) {
    try {
      call(method, params);
      fail(method + " should fail");
    } catch (XmlRpcException e) {
      assertEquals(code, e.getCode());
      assertTrue(e.getMessage().contains(message), e.getMessage());
    }
  }

  private String post(String xml) {
    return new String(server.execute(stream(xml), "", ""), StandardCharsets.UTF_8);
  }

  private static ByteArrayInputStream stream(String xml) {
    return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
  }

  public static class Handler implements XmlRpcHandler {
    public String getName() {
      return "test";
    }

    public Object echo(Hashtable<String, Object> value) {
      return value;
    }

    public Object echo(byte[] value) {
      return value;
    }

    public String quote(String text) {
      return "<" + text + ">";
    }

    public String add(int number, boolean flag) {
      return number + " " + flag;
    }

    public String add(String text) {
      return text;
    }

    public String fail() throws XmlRpcException {
      throw new XmlRpcException(7, "no & <way>");
    }

    public String boom() {
      throw new IllegalStateException("boom");
    }

    public String nothing() {
      return null;
    }
  }

  public static class Secret extends AuthXmlRpcHandler {
    public String getName() {
      return "secret";
    }

    protected boolean authenticate(String user, String password) {
      return "right".equals(password);
    }

    public String get() {
      return "treasure";
    }

    public int twice(int number) {
      return 2 * number;
    }
  }
}
