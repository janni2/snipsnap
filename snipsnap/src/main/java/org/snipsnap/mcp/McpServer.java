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

package org.snipsnap.mcp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Answers the messages of the Model Context Protocol, with which AI agents use the tools of other programs.
 * Nothing is remembered between two messages.
 * <p>
 * Since the revision 2026-07-28 every request says which version it uses. Older clients introduce
 * themselves with the method "initialize" first, both are understood.
 *
 * @see <a href="https://modelcontextprotocol.io/specification/2026-07-28">the specification</a>
 */
public class McpServer {
  private static final Logger LOG = LoggerFactory.getLogger(McpServer.class);

  static final String VERSION = "2026-07-28";
  static final List<String> OLD_VERSIONS = List.of("2025-11-25", "2025-06-18");

  static final int PARSE_ERROR = -32700;
  static final int INVALID_REQUEST = -32600;
  static final int METHOD_NOT_FOUND = -32601;
  static final int INVALID_PARAMS = -32602;
  static final int INTERNAL_ERROR = -32603;
  static final int HEADER_MISMATCH = -32020;
  static final int UNSUPPORTED_VERSION = -32022;

  private static final String PREFIX = "io.modelcontextprotocol/";
  private static final int MINUTES = 5 * 60 * 1000;
  private static final JsonMapper JSON = JsonMapper.shared();

  /**
   * @param status the HTTP status
   * @param body   null if there is nothing to say
   */
  public record Answer(int status, String body) {
  }

  private static class Failure extends Exception {
    private final int code;
    private final transient JsonNode data;

    Failure(int code, String message) {
      this(code, message, null);
    }

    Failure(int code, String message, JsonNode data) {
      super(message, null, false, false);
      this.code = code;
      this.data = data;
    }
  }

  private final WikiTools tools;
  private final String programVersion;

  public McpServer(WikiTools tools, String programVersion) {
    this.tools = tools;
    this.programVersion = programVersion;
  }

  /** @param headers returns the HTTP header with a name, or null */
  public Answer answer(byte[] message, UnaryOperator<String> headers) {
    JsonNode request;
    try {
      request = JSON.readTree(message);
    } catch (RuntimeException e) {
      return failed(null, new Failure(PARSE_ERROR, "Parse error"), true);
    }
    JsonNode id = request.get("id");
    if (!request.isObject() || !"2.0".equals(text(request.get("jsonrpc"))) || text(request.get("method")) == null
      || id != null && !id.isString() && !id.isIntegralNumber()) {
      return failed(null, new Failure(INVALID_REQUEST, "Invalid request"), true);
    }
    if (id == null) {
      // a notification, there is none this server has to act on
      return new Answer(202, null);
    }
    String method = request.get("method").stringValue();
    JsonNode params = request.path("params");
    String version = text(params.path("_meta").get(PREFIX + "protocolVersion"));
    boolean old = version == null && !VERSION.equals(headers.apply("MCP-Protocol-Version"))
      && !"server/discover".equals(method);
    try {
      ObjectNode result;
      if (old) {
        result = answerOld(method, params);
      } else {
        checkRequest(method, params, version, headers);
        result = answer(method, params);
      }
      ObjectNode response = response(id);
      response.set("result", result);
      return new Answer(200, response.toString());
    } catch (Failure e) {
      return failed(id, e, !old);
    } catch (RuntimeException e) {
      LOG.error("unable to answer {}", method.replaceAll("\\p{Cntrl}", " "), e);
      return failed(id, new Failure(INTERNAL_ERROR, "Internal error"), !old);
    }
  }

  private ObjectNode answer(String method, JsonNode params) throws Failure {
    ObjectNode result = switch (method) {
      case "server/discover" -> {
        ObjectNode server = describe();
        server.putArray("supportedVersions").add(VERSION);
        yield cacheable(server);
      }
      case "tools/list" -> cacheable(listTools());
      case "tools/call" -> callTool(params);
      default -> throw new Failure(METHOD_NOT_FOUND, "Method not found");
    };
    result.put("resultType", "complete");
    result.putObject("_meta").set(PREFIX + "serverInfo", serverInfo());
    return result;
  }

  private ObjectNode answerOld(String method, JsonNode params) throws Failure {
    return switch (method) {
      case "initialize" -> {
        String wanted = text(params.get("protocolVersion"));
        ObjectNode server = describe();
        server.put("protocolVersion", OLD_VERSIONS.contains(wanted) ? wanted : OLD_VERSIONS.get(0));
        server.set("serverInfo", serverInfo());
        yield server;
      }
      case "ping" -> object();
      case "tools/list" -> listTools();
      case "tools/call" -> callTool(params);
      default -> throw new Failure(METHOD_NOT_FOUND, "Method not found");
    };
  }

  /** Proxies only look at the headers, so they must not tell anything else than the message. */
  private static void checkRequest(String method, JsonNode params, String version, UnaryOperator<String> headers) throws Failure {
    if (version == null) {
      throw new Failure(INVALID_PARAMS, "_meta with " + PREFIX + "protocolVersion is required");
    }
    checkHeader("MCP-Protocol-Version", headers.apply("MCP-Protocol-Version"), version);
    if (!VERSION.equals(version)) {
      ObjectNode data = object();
      data.putArray("supported").add(VERSION);
      data.put("requested", version);
      throw new Failure(UNSUPPORTED_VERSION, "Unsupported protocol version", data);
    }
    checkHeader("Mcp-Method", headers.apply("Mcp-Method"), method);
    String name = text(params.get("name"));
    if ("tools/call".equals(method) && name != null) {
      checkHeader("Mcp-Name", decode(headers.apply("Mcp-Name")), name);
    }
    if (!params.path("_meta").path(PREFIX + "clientCapabilities").isObject()) {
      throw new Failure(INVALID_PARAMS, "_meta with " + PREFIX + "clientCapabilities is required");
    }
  }

  private static void checkHeader(String name, String value, String expected) throws Failure {
    if (!expected.equals(value)) {
      throw new Failure(HEADER_MISMATCH, "The header " + name + " is missing or does not match the message");
    }
  }

  /** Names that do not fit into a header are written as =?base64?...?= */
  private static String decode(String header) {
    if (header == null || !header.startsWith("=?base64?") || !header.endsWith("?=") || header.length() < 11) {
      return header;
    }
    try {
      return new String(Base64.getDecoder().decode(header.substring(9, header.length() - 2)), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private static ObjectNode describe() {
    ObjectNode server = object();
    server.putObject("capabilities").putObject("tools");
    server.put("instructions", WikiTools.INSTRUCTIONS);
    return server;
  }

  private ObjectNode serverInfo() {
    return object().put("name", "SnipSnap").put("version", programVersion);
  }

  private ObjectNode listTools() {
    ObjectNode result = object();
    ArrayNode offered = (ArrayNode) JSON.readTree(WikiTools.DESCRIPTION);
    if (tools.mayWrite()) {
      offered.addAll((ArrayNode) JSON.readTree(WikiTools.WRITING));
    }
    result.set("tools", offered);
    return result;
  }

  private ObjectNode callTool(JsonNode params) throws Failure {
    String name = text(params.get("name"));
    WikiTools.Result answer = name == null ? null : tools.call(name, params.path("arguments"));
    if (answer == null) {
      throw new Failure(INVALID_PARAMS, "Unknown tool");
    }
    ObjectNode result = object();
    result.putArray("content").addObject().put("type", "text").put("text", answer.text());
    result.put("isError", answer.failed());
    return result;
  }

  /** Not for long, an administrator can allow or forbid to write at any time. */
  private static ObjectNode cacheable(ObjectNode result) {
    return result.put("ttlMs", MINUTES).put("cacheScope", "private");
  }

  /** @param useStatus older clients expect the status 200 for an error in a valid message */
  private static Answer failed(JsonNode id, Failure failure, boolean useStatus) {
    ObjectNode response = response(id);
    ObjectNode error = response.putObject("error").put("code", failure.code).put("message", failure.getMessage());
    if (failure.data != null) {
      error.set("data", failure.data);
    }
    int status = !useStatus || failure.code == INTERNAL_ERROR ? 200 : failure.code == METHOD_NOT_FOUND ? 404 : 400;
    return new Answer(status, response.toString());
  }

  private static ObjectNode response(JsonNode id) {
    ObjectNode response = object().put("jsonrpc", "2.0");
    response.set("id", id);
    return response;
  }

  private static ObjectNode object() {
    return JsonNodeFactory.instance.objectNode();
  }

  private static String text(JsonNode node) {
    return node != null && node.isString() ? node.stringValue() : null;
  }
}
