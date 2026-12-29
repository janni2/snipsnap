package org.snipsnap.mcp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.proposal.Proposal;
import org.snipsnap.proposal.ProposalStorage;
import org.snipsnap.proposal.Proposals;
import org.snipsnap.snip.BlogImpl;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.components.IndexerService;
import org.snipsnap.components.SearchResult;
import org.snipsnap.components.SearchService;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.label.Labels;
import org.snipsnap.api.user.User;
import org.snipsnap.user.Permissions;
import org.snipsnap.user.Roles;
import org.snipsnap.snip.SnipTestSupport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class McpServerTest extends SnipTestSupport {
  private static final String META = "\"_meta\":{\"io.modelcontextprotocol/protocolVersion\":\"2026-07-28\","
    + "\"io.modelcontextprotocol/clientCapabilities\":{}}";

  private final Map<String, Snip> pages = new HashMap<>();
  private McpServer server;
  private Proposals proposals;
  private int limit;

  @BeforeEach
  public void createServer() {
    startComponents();
    Snip snip = SnipFactory.createSnip("Größe", "The server is called **heron**.");
    snip.setLabels(new Labels(snip, "SnipLabel:Type:Server"));
    snip.setCUser("anna");
    snip.setMUser("ben");
    snip.setCTime(Instant.parse("2026-01-02T03:04:05Z"));
    snip.setMTime(Instant.parse("2026-02-03T04:05:06.789Z"));
    pages.clear();
    pages.put("Größe", snip);
    addPage(pages, "Type/Meeting", "|Field|Kind|Details|\n|-|-|-|\n|Date|date|required|\n|With|pages|\n|State|choice|planned, done|");
    addPage(pages, "Old", "---\nType: Meeting\nDate: 2026-01-01\nWith: [[Anna]], [[Ben|B]]\nState: done\n---\ntext");
    addPage(pages, "New", "---\nType: meeting\nDate: 2026-02-01\nWith: [[Ben]]\n---\n");
    addPage(pages, "Plan", "---\nType: Meeting\nState: planned\n---\n");
    SnipSpace space = fake(SnipSpace.class, (proxy, method, args) -> switch (method) {
      case "load" -> pages.get(args[0]);
      case "exists" -> pages.containsKey(args[0]);
      case "getAll" -> List.copyOf(pages.values());
      case "create" -> {
        addPage(pages, (String) args[0], (String) args[1]);
        yield pages.get(args[0]);
      }
      case "getBlog" -> new BlogImpl((SnipSpace) proxy, "start", Application.get().getConfiguration());
      case "match" -> pages.values().stream().filter(page -> page.getName().startsWith((String) args[0])).toArray(Snip[]::new);
      default -> null;
    });
    proposals = new Proposals(new MemoryStorage(), space);
    IndexerService index = fake(IndexerService.class, (proxy, method, args) -> {
      limit = (int) args[1];
      if ("broken".equals(args[0])) {
        throw new IllegalStateException("secret");
      }
      return "heron".equals(args[0]) ? new SearchResult(List.of("Größe", "deleted"), 2) : SearchResult.EMPTY;
    });
    server = new McpServer(new WikiTools(new SearchService(index), space, Application.get().getConfiguration(), proposals), "1.2");
  }

  private static void addPage(Map<String, Snip> pages, String name, String content) {
    pages.put(name, SnipFactory.createSnip(name, content));
    pages.get(name).setLabels(new Labels(pages.get(name), ""));
    pages.get(name).setPermissions(new Permissions());
  }

  private void addPage(String name, String content, String day) {
    addPage(pages, name, content);
    pages.get(name).setMTime(LocalDate.parse(day).atStartOfDay(ZoneId.systemDefault()).toInstant());
  }

  private static class MemoryStorage implements ProposalStorage {
    private final List<Proposal> all = new ArrayList<>();

    @Override
    public void create(Proposal proposal) {
      all.add(proposal);
    }

    @Override
    public List<Proposal> loadAll() {
      return List.copyOf(all);
    }

    @Override
    public void remove(String id) {
      all.removeIf(proposal -> proposal.id().equals(id));
    }
  }

  private interface Answers {
    Object answer(Object proxy, String method, Object[] args);
  }

  private static <T> T fake(Class<T> type, Answers answers) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
      (proxy, method, args) -> answers.answer(proxy, method.getName(), args)));
  }

  private static JsonNode body(McpServer.Answer answer) {
    return JsonMapper.shared().readTree(answer.body());
  }

  private McpServer.Answer send(String message, Map<String, String> headers) {
    return server.answer(message.getBytes(StandardCharsets.UTF_8), headers::get);
  }

  private static Map<String, String> headers(String method) {
    return new HashMap<>(Map.of("MCP-Protocol-Version", "2026-07-28", "Mcp-Method", method));
  }

  private McpServer.Answer send(String method) {
    return send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"" + method + "\",\"params\":{" + META + "}}", headers(method));
  }

  private McpServer.Answer old(String method, String params) {
    return send("{\"jsonrpc\":\"2.0\",\"id\":\"a\",\"method\":\"" + method + "\",\"params\":" + params + "}", Map.of());
  }

  private JsonNode tool(String name, String arguments) {
    McpServer.Answer answer = old("tools/call", "{\"name\":\"" + name + "\",\"arguments\":" + arguments + "}");
    assertEquals(200, answer.status());
    return body(answer).get("result");
  }

  private static String text(JsonNode result) {
    return result.get("content").get(0).get("text").stringValue();
  }

  private static void assertError(int status, int code, McpServer.Answer answer) {
    assertEquals(status, answer.status(), answer.body());
    assertEquals(code, body(answer).get("error").get("code").intValue());
  }

  @Test
  public void testPagesToCheck() {
    pages.clear();
    addPage("Home", "[[Fresh]] [[Forgotten]]", LocalDate.now().toString());
    addPage("Fresh", "text", LocalDate.now().toString());
    addPage("Forgotten", "text", LocalDate.now().minusDays(200).toString());
    assertEquals(List.of("Forgotten", "Home"), names("pages_to_check", "{}"));
    assertEquals(List.of("Home"), names("pages_to_check", "{\"days\":300}"));
    String found = text(tool("pages_to_check", "{\"limit\":1}"));
    assertTrue(found.startsWith("2 found, 1 shown"), found);
    assertTrue(found.contains("Needs care: not changed or checked for a long time"), found);
    for (String arguments : List.of("{\"days\":-1}", "{\"days\":\"x\"}", "{\"days\":1.5}", "{\"limit\":0}")) {
      assertTrue(tool("pages_to_check", arguments).get("isError").booleanValue(), arguments);
    }
    pages.clear();
    assertEquals("No page needs care.", text(tool("pages_to_check", "{}")));
  }

  @Test
  public void testDiscover() {
    McpServer.Answer answer = send("server/discover");
    assertEquals(200, answer.status());
    JsonNode result = body(answer).get("result");
    assertEquals("[\"2026-07-28\"]", result.get("supportedVersions").toString());
    assertEquals("{\"tools\":{}}", result.get("capabilities").toString());
    assertEquals("complete", result.get("resultType").stringValue());
    assertEquals("SnipSnap", result.at("/_meta/io.modelcontextprotocol~1serverInfo/name").stringValue());
    assertTrue(result.has("ttlMs") && result.has("cacheScope"));
  }

  @Test
  public void testTools() {
    JsonNode tools = body(send("tools/list")).get("result").get("tools");
    assertEquals(8, tools.size());
    assertEquals(tools, body(old("tools/list", "{}")).get("result").get("tools"));
    for (JsonNode tool : tools) {
      assertTrue(tool.at("/annotations/readOnlyHint").booleanValue());
    }
    for (int i : new int[]{1, 3, 4, 5}) {
      assertEquals(WikiTools.MAX_LIMIT, tools.get(i).at("/inputSchema/properties/limit/maximum").intValue());
      assertEquals(WikiTools.DEFAULT_LIMIT, tools.get(i).at("/inputSchema/properties/limit/default").intValue());
    }
  }

  @Test
  public void testReadPage() {
    String call = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"read_page\","
      + "\"arguments\":{\"name\":\"Größe\"}," + META + "}}";
    Map<String, String> headers = headers("tools/call");
    assertError(400, McpServer.HEADER_MISMATCH, send(call, headers));
    headers.put("Mcp-Name", "search_pages");
    assertError(400, McpServer.HEADER_MISMATCH, send(call, headers));
    for (String name : List.of("read_page", "=?base64?cmVhZF9wYWdl?=")) {
      headers.put("Mcp-Name", name);
      JsonNode result = body(send(call, headers)).get("result");
      assertFalse(result.get("isError").booleanValue());
      assertEquals("""
        Page: Größe
        Address: ADDRESS/space/Gr%C3%B6%C3%9Fe
        Created: 2026-01-02T03:04:05Z by anna
        Last change: 2026-02-03T04:05:06Z by ben
        Labels: Type=Server

        The server is called **heron**.""".replace("ADDRESS", Application.get().getConfiguration().getUrl()), text(result));
    }
  }

  @Test
  public void testToolErrorsAreForTheAgent() {
    assertTrue(tool("read_page", "{\"name\":\"none\"}").get("isError").booleanValue());
    for (String arguments : List.of("{}", "{\"name\":1}", "{\"name\":\" \"}", "null", "[]")) {
      assertTrue(tool("read_page", arguments).get("isError").booleanValue(), arguments);
      assertTrue(tool("search_pages", arguments).get("isError").booleanValue(), arguments);
    }
    for (String limit : List.of("0", "51", "\"5\"", "1.5", "99999999999")) {
      assertTrue(tool("search_pages", "{\"query\":\"heron\",\"limit\":" + limit + "}").get("isError").booleanValue(), limit);
    }
  }

  @Test
  public void testSearch() {
    String found = text(tool("search_pages", "{\"query\":\"heron\"}"));
    assertEquals(10, limit);
    assertTrue(found.startsWith("2 found, 1 shown\n\nPage: Größe\n"), found);
    assertTrue(found.endsWith("Excerpt: The server is called **heron**.\n"), found);
    tool("search_pages", "{\"query\":\"heron\",\"limit\":3}");
    assertEquals(3, limit);
    JsonNode nothing = tool("search_pages", "{\"query\":\"stork\"}");
    assertTrue(text(nothing).startsWith("Nothing found"));
    assertFalse(nothing.get("isError").booleanValue());
  }

  @Test
  public void testTypes() {
    assertEquals("Type: Meeting\n  Date (date, required)\n  With (pages)\n  State (choice: planned, done)\n", text(tool("list_types", "{}")));
  }

  private List<String> find(String arguments) {
    return text(tool("find_pages", arguments)).lines().filter(line -> line.startsWith("Page: ")).map(line -> line.substring(6)).toList();
  }

  @Test
  public void testFindPages() {
    assertEquals(List.of("New", "Old", "Plan"), find("{\"type\":\"Meeting\"}"));
    assertEquals(List.of("New", "Old"), find("{\"type\":\"Meeting\",\"fields\":{\"with\":\"ben\"}}"));
    assertEquals(List.of("Old"), find("{\"type\":\"Meeting\",\"fields\":{\"With\":\"Ben\",\"State\":\"done\"}}"));
    assertEquals(List.of(), find("{\"type\":\"Meeting\",\"fields\":{\"With\":\"An\"}}"));
    assertEquals(List.of(), find("{\"type\":\"Server\"}"));
    String found = text(tool("find_pages", "{\"type\":\"Meeting\",\"limit\":1}"));
    assertTrue(found.startsWith("3 found, 1 shown\n\nPage: New\n"), found);
    assertTrue(found.endsWith("Fields:\n  Type: meeting\n  Date: 2026-02-01\n  With: [[Ben]]\n"), found);
    for (String arguments : List.of("{}", "{\"type\":\"Meeting\",\"limit\":0}", "{\"type\":\"Meeting\",\"fields\":[]}",
      "{\"type\":\"Meeting\",\"fields\":{\"With\":1}}")) {
      assertTrue(tool("find_pages", arguments).get("isError").booleanValue(), arguments);
    }
  }

  @Test
  public void testExcerpt() {
    String text = "a ".repeat(300) + "the  Heron\nis here" + " b".repeat(300);
    String excerpt = WikiTools.excerpt(text, "\"heron\" x");
    assertTrue(excerpt.contains("the Heron is here"), excerpt);
    assertTrue(excerpt.startsWith("…") && excerpt.endsWith("…"));
    assertTrue(WikiTools.excerpt(text, "herons").contains("the Heron is here"));
    assertEquals("short", WikiTools.excerpt("short", "other"));
    assertEquals("", WikiTools.excerpt("", "x"));
    assertTrue(WikiTools.excerpt("İ".repeat(500) + "heron", "heron").contains("heron"));
  }

  private List<String> names(String tool, String arguments) {
    return text(tool(tool, arguments)).lines().filter(line -> line.startsWith("Page: ")).map(line -> line.substring(6)).toList();
  }

  @Test
  public void testRecentChanges() {
    addPage("SnipSnap/config", "secret", "2026-03-09");
    addPage("Start", "text", "2026-03-01");
    addPage("start/2026-03-02/1", "text", "2026-03-02");
    assertEquals(List.of("start/2026-03-02/1", "Start", "Größe"), names("recent_changes", "{}"));
    assertEquals(List.of("start/2026-03-02/1"), names("recent_changes", "{\"limit\":1}"));
    assertEquals(List.of("start/2026-03-02/1", "Start"), names("recent_changes", "{\"since\":\"2026-03-01\"}"));
    assertEquals("Nothing was changed.", text(tool("recent_changes", "{\"since\":\"2026-03-03\"}")));
    for (String arguments : List.of("{\"since\":\"monday\"}", "{\"since\":5}", "{\"limit\":0}")) {
      assertTrue(tool("recent_changes", arguments).get("isError").booleanValue(), arguments);
    }
  }

  @Test
  public void testLinks() {
    addPage("Ben", "I am [[Ben]].", "2026-03-01");
    addPage("Notes", "Ask [[ben#Phone|him]].", "2026-03-01");
    addPage("Code", "Ben writes `[[Ben]]` for a link to [[Benno]].", "2026-03-01");
    assertEquals(List.of("New", "Notes", "Old"), names("find_links", "{\"name\":\"Ben\"}"));
    assertTrue(text(tool("find_links", "{\"name\":\"Ben\",\"limit\":1}")).startsWith("3 found, 1 shown"));
    assertEquals(List.of("Code"), names("find_links", "{\"name\":\"Benno\"}"));
    assertFalse(tool("find_links", "{\"name\":\"Plan\"}").get("isError").booleanValue());
    for (String arguments : List.of("{}", "{\"name\":\"none\"}", "{\"name\":\"Ben\",\"limit\":0}")) {
      assertTrue(tool("find_links", arguments).get("isError").booleanValue(), arguments);
    }
  }

  private static void login(String name, String roles, String mayWrite) {
    Application.get().getConfiguration().setPermAgentsWrite(mayWrite);
    User user = new User(name, "secret", "");
    user.setRoles(new Roles(roles));
    Application.get().setUser(user);
  }

  private int countTools() {
    return body(old("tools/list", "{}")).get("result").get("tools").size();
  }

  private String write(String tool, String name, String content) {
    JsonNode result = tool(tool, JsonMapper.shared().createObjectNode().put("name", name).put("content", content).toString());
    return result.get("isError").booleanValue() ? "refused" : text(result);
  }

  @Test
  public void testWritingHasToBeAllowed() {
    login("bot", "", "deny");
    assertEquals(8, countTools());
    assertEquals("refused", write("create_page", "Fact", "text"));
    assertEquals("refused", write("append_to_page", "Plan", "text"));
    login("Guest", "", "allow");
    Application.get().getUser().setGuest(true);
    assertEquals(8, countTools());
    assertEquals("refused", write("create_page", "Fact", "text"));
    Application.get().setUser(null);
    assertEquals("refused", write("append_to_page", "Plan", "text"));
    assertFalse(pages.containsKey("Fact"));
    assertFalse(pages.get("Plan").getContent().contains("text"));
  }

  @Test
  public void testWriting() {
    login("bot", "", "allow");
    assertEquals(12, countTools());
    assertTrue(write("create_page", " Fact ", "---\nType: Meeting\nChecked: 2026-01-01\n---\ntext").contains("not checked by a person"));
    assertTrue(pages.get("Fact").getContent().matches("---\nType: Meeting\nAI agent: [-\\d]+, \\[\\[bot]]\n---\ntext"), pages.get("Fact").getContent());
    assertEquals("refused", write("create_page", "Fact", "other"));
    assertTrue(write("append_to_page", "Fact", "more").startsWith("Added."));
    assertTrue(pages.get("Fact").getContent().endsWith("text\n\nmore"));
    assertEquals("refused", write("append_to_page", "none", "text"));
    addPage(pages, "bot", "I am an agent.");
    assertFalse(write("append_to_page", "Fact", "See [[Plan]].").contains("do not exist"));
    assertTrue(write("append_to_page", "Fact", "See [[Paln]] and [[Plan]].").contains("Links to pages that do not exist: Paln\n"));
    for (String name : List.of("SnipSnap/config/x", "snipsnap/x", "start/2026-01-01/1", "comment-start-1", "a/../b", "/a", "a/", "a//b", ".", "a\nb",
      "a[b", "a|b", "<b>", " ", "x".repeat(101))) {
      assertEquals("refused", write("create_page", name, "text"), name);
    }
    assertEquals("refused", write("create_page", "Empty", " "));
    pages.get("Fact").getPermissions().add(Permissions.EDIT_SNIP, Roles.EDITOR);
    assertEquals("refused", write("append_to_page", "Fact", "locked"));
    addPage(pages, "start/2026-01-01/1", "post");
    assertEquals("refused", write("append_to_page", "start/2026-01-01/1", "text"));
  }

  private String propose(String name, String content) {
    JsonNode result = tool("propose_page", JsonMapper.shared().createObjectNode().put("name", name).put("content", content)
      .put("reason", "because").toString());
    return result.get("isError").booleanValue() ? "refused" : text(result);
  }

  @Test
  public void testProposals() {
    login("bot", "", "deny");
    assertEquals("refused", propose("Fact", "text"));
    login("bot", "", "allow");
    assertTrue(propose("Fact", "See [[Plan]] and [[Paln]].").endsWith("Links to pages that do not exist: Paln\n"));
    assertFalse(pages.containsKey("Fact"));
    assertEquals(List.of("Fact"), proposals.getAll().stream().map(Proposal::page).toList());
    assertTrue(propose("Fact", "better").startsWith("Proposed."));
    assertEquals(List.of("better"), proposals.getAll().stream().map(Proposal::content).toList());
    assertEquals("refused", propose("Größe", "The server is called **heron**."));
    addPage(pages, "start/2026-01-01/1", "post");
    for (String name : List.of("SnipSnap/config", "start/2026-01-01/1", "comment-start-1", "a[b", " ")) {
      assertEquals("refused", propose(name, "text"), name);
    }
    assertEquals("refused", propose("Fact", " "));
    assertEquals(1, proposals.getAll().size());
  }

  @Test
  public void testNotes() {
    addPage("start", "{weblog}", "2026-01-01");
    login("bot", "", "allow");
    String note = "{\"title\":\"Disk\",\"content\":\"It is full.\"}";
    assertTrue(tool("write_note", note).get("isError").booleanValue());
    login("bot", "Editor", "allow");
    assertTrue(tool("write_note", "{\"title\":\"Disk\"}").get("isError").booleanValue());
    assertTrue(text(tool("write_note", note)).startsWith("Posted."));
    String name = "start/" + LocalDate.now() + "/1";
    assertEquals("# Disk\n\nIt is full.\n\n\u2014 AI agent, [[bot]]", pages.get(name).getContent());
    addPage("start/2026-01-01/1", "used", "2026-01-01");
    addPage("start/2026-01-02/1", "See [[" + name + "]].", "2026-01-01");
    addPage("Page", "From [[start/2026-01-01/1]].", "2026-01-01");
    assertEquals(List.of("start/2026-01-02/1", name), names("loose_notes", "{}").stream().sorted().toList());
    assertTrue(text(tool("loose_notes", "{}")).contains("It is full."));
    assertTrue(tool("loose_notes", "{\"limit\":0}").get("isError").booleanValue());
    propose("Disks", "From [[" + name + "]].");
    assertEquals(List.of("start/2026-01-02/1"), names("loose_notes", "{}"));
    pages.remove("start/2026-01-02/1");
    assertEquals("There are no loose notes.", text(tool("loose_notes", "{}")));
  }

  @Test
  public void testOlderClients() {
    JsonNode result = body(old("initialize", "{\"protocolVersion\":\"2025-06-18\"}")).get("result");
    assertEquals("2025-06-18", result.get("protocolVersion").stringValue());
    assertEquals("SnipSnap", result.at("/serverInfo/name").stringValue());
    assertEquals("2025-11-25", body(old("initialize", "{\"protocolVersion\":\"1\"}")).at("/result/protocolVersion").stringValue());
    assertEquals("{\"jsonrpc\":\"2.0\",\"id\":\"a\",\"result\":{}}", old("ping", "{}").body());
    assertError(200, McpServer.METHOD_NOT_FOUND, old("resources/list", "{}"));
    McpServer.Answer notification = send("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}", Map.of());
    assertEquals(202, notification.status());
    assertNull(notification.body());
  }

  @Test
  public void testRefused() {
    assertError(400, McpServer.PARSE_ERROR, send("{", Map.of()));
    for (String message : List.of("", "[]", "1", "{}", "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}",
      "{\"jsonrpc\":\"2.0\",\"id\":null,\"method\":\"ping\"}", "{\"jsonrpc\":\"2.0\",\"id\":{},\"method\":\"ping\"}")) {
      assertEquals(400, send(message, Map.of()).status(), message);
    }
    assertError(404, McpServer.METHOD_NOT_FOUND, send("resources/list"));
    assertError(404, McpServer.METHOD_NOT_FOUND, send("initialize"));
    assertError(200, McpServer.INVALID_PARAMS, old("tools/call", "{\"name\":\"delete_page\"}"));
    assertError(400, McpServer.INVALID_PARAMS, old("server/discover", "{}"));
    assertError(400, McpServer.HEADER_MISMATCH,
      send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{" + META + "}}", headers("tools/call")));

    Map<String, String> future = headers("tools/list");
    future.put("MCP-Protocol-Version", "2099-01-01");
    McpServer.Answer answer = send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{"
      + META.replace("2026-07-28", "2099-01-01") + "}}", future);
    assertError(400, McpServer.UNSUPPORTED_VERSION, answer);
    assertEquals("{\"supported\":[\"2026-07-28\"],\"requested\":\"2099-01-01\"}", body(answer).at("/error/data").toString());
  }

  @Test
  public void testErrorsAreNotTold() {
    McpServer.Answer answer = old("tools/call", "{\"name\":\"search_pages\",\"arguments\":{\"query\":\"broken\"}}");
    assertError(200, McpServer.INTERNAL_ERROR, answer);
    assertFalse(answer.body().contains("secret"));
  }
}
