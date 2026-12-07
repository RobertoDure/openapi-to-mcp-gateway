package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.port.in.GetGateway;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.application.port.in.ListTools;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.policy.ScopePolicy;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.HmacRequestStateCodec;
import io.modelcontextprotocol.modern.server.McpServer;
import io.modelcontextprotocol.modern.server.RequestStateCodec;
import io.modelcontextprotocol.modern.server.feature.ToolsFeature;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcModernServerTransport;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Per-gateway Modern servers behind one router. Rebuilds when the gateway's specification changes,
 * evicts the least recently used above the cap, and closes what it evicts.
 */
public final class GatewayServerRegistry implements AutoCloseable {

  public static final String MCP_ENDPOINT = "/mcp/{gatewayId}";

  private final ListTools listTools;
  private final GetGateway getGateway;
  private final CallToolHandler callToolHandler;
  private final ScopePolicy scopePolicy;
  private final McpJsonMapper jsonMapper;
  private final io.modelcontextprotocol.server.McpTransportContextExtractor<ServerRequest>
      contextExtractor;
  private final int maxServers;
  private final RequestStateCodec requestStateCodec;
  private final Map<GatewayId, GatewayMcpServer> servers;

  public GatewayServerRegistry(
      ListTools listTools,
      GetGateway getGateway,
      InvokeTool invokeTool,
      ScopePolicy scopePolicy,
      int maxServers,
      Function<ServerRequest, CallerIdentity> callerResolver,
      byte[] requestStateKey) {
    if (maxServers < 1) {
      throw new IllegalArgumentException("maxServers must be positive");
    }
    this.listTools = listTools;
    this.getGateway = getGateway;
    this.callToolHandler = new CallToolHandler(invokeTool);
    this.scopePolicy = scopePolicy;
    this.jsonMapper = McpJsonDefaults.getMapper();
    this.contextExtractor =
        request -> {
          CallerIdentity caller = callerResolver.apply(request);
          return caller == null
              ? McpTransportContext.EMPTY
              : McpTransportContext.create(Map.of(CallerContext.KEY, caller));
        };
    this.maxServers = maxServers;
    this.requestStateCodec =
        requestStateKey == null || requestStateKey.length == 0
            ? null
            : HmacRequestStateCodec.builder().key(requestStateKey).build();
    this.servers = new LinkedHashMap<>(16, 0.75f, true);
  }

  /** Returns the server for the gateway, rebuilding it if the specification changed. */
  public synchronized GatewayMcpServer acquire(GatewayId gatewayId) {
    GatewayView gateway;
    try {
      gateway = getGateway.handle(gatewayId);
    } catch (RuntimeException e) {
      // A deleted gateway must not keep a cached server alive.
      evict(gatewayId);
      throw e;
    }
    String fingerprint = gateway.specHash() + ":" + gateway.updatedAt();
    GatewayMcpServer cached = servers.get(gatewayId);
    if (cached != null && cached.fingerprint().equals(fingerprint)) {
      return cached;
    }
    if (cached != null) {
      servers.remove(gatewayId);
      cached.close();
    }
    GatewayMcpServer built = build(gatewayId);
    servers.put(gatewayId, built);
    evictIfNecessary();
    return built;
  }

  public synchronized void evict(GatewayId gatewayId) {
    GatewayMcpServer removed = servers.remove(gatewayId);
    if (removed != null) {
      removed.close();
    }
  }

  public synchronized int size() {
    return servers.size();
  }

  @Override
  public synchronized void close() {
    servers.values().forEach(GatewayMcpServer::close);
    servers.clear();
  }

  private GatewayMcpServer build(GatewayId gatewayId) {
    ToolListView surface = listTools.handle(gatewayId);
    ToolSurfaceMapper mapper = new ToolSurfaceMapper(scopePolicy, callToolHandler, gatewayId);
    McpServer.Builder serverBuilder =
        McpServer.builder()
            .serverInfo(
                new McpSchema.Implementation(
                    "openapi-mcp-gateway", null, "0.1.0", null, null, null))
            .jsonMapper(jsonMapper)
            .feature(ToolsFeature.ofSync(mapper.repository(surface.tools())));
    if (requestStateCodec != null) {
      serverBuilder.requestStateCodec(requestStateCodec);
    }
    McpServer server = serverBuilder.build();
    WebMvcModernServerTransport transport =
        WebMvcModernServerTransport.builder(server)
            .jsonMapper(jsonMapper)
            .messageEndpoint(MCP_ENDPOINT)
            .maxRequestSize(16 * 1024 * 1024)
            .contextExtractor(contextExtractor)
            .build();
    GatewayView gateway = getGateway.handle(gatewayId);
    return new GatewayMcpServer(
        gatewayId,
        gateway.specHash() + ":" + gateway.updatedAt(),
        surface.tools().size(),
        server,
        transport);
  }

  private void evictIfNecessary() {
    Iterator<Map.Entry<GatewayId, GatewayMcpServer>> iterator = servers.entrySet().iterator();
    while (servers.size() > maxServers && iterator.hasNext()) {
      Map.Entry<GatewayId, GatewayMcpServer> eldest = iterator.next();
      iterator.remove();
      eldest.getValue().close();
    }
  }
}
