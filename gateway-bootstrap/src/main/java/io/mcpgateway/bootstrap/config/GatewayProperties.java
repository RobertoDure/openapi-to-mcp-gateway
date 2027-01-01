package io.mcpgateway.bootstrap.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Every tunable, in one place. Secrets come from the environment only. */
@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {

  private final Tools tools = new Tools();
  private final Mcp mcp = new Mcp();
  private final Spec spec = new Spec();
  private final RateLimit rateLimit = new RateLimit();
  private final Security security = new Security();
  private final Dev dev = new Dev();
  private final Map<String, Credential> credentials = new LinkedHashMap<>();
  private String credentialKey;

  public Tools getTools() {
    return tools;
  }

  public Mcp getMcp() {
    return mcp;
  }

  public Spec getSpec() {
    return spec;
  }

  public RateLimit getRateLimit() {
    return rateLimit;
  }

  public Security getSecurity() {
    return security;
  }

  public Dev getDev() {
    return dev;
  }

  public Map<String, Credential> getCredentials() {
    return credentials;
  }

  public String getCredentialKey() {
    return credentialKey;
  }

  public void setCredentialKey(String credentialKey) {
    this.credentialKey = credentialKey;
  }

  public static class Tools {
    private int maxSurfaceTokens = 6000;
    private int maxResultBytes = 65_536;
    private int maxErrorBytes = 8_192;
    private Duration upstreamTimeout = Duration.ofSeconds(5);
    private boolean allowMutating = true;

    public int getMaxSurfaceTokens() {
      return maxSurfaceTokens;
    }

    public void setMaxSurfaceTokens(int maxSurfaceTokens) {
      this.maxSurfaceTokens = maxSurfaceTokens;
    }

    public int getMaxResultBytes() {
      return maxResultBytes;
    }

    public void setMaxResultBytes(int maxResultBytes) {
      this.maxResultBytes = maxResultBytes;
    }

    public int getMaxErrorBytes() {
      return maxErrorBytes;
    }

    public void setMaxErrorBytes(int maxErrorBytes) {
      this.maxErrorBytes = maxErrorBytes;
    }

    public Duration getUpstreamTimeout() {
      return upstreamTimeout;
    }

    public void setUpstreamTimeout(Duration upstreamTimeout) {
      this.upstreamTimeout = upstreamTimeout;
    }

    public boolean isAllowMutating() {
      return allowMutating;
    }

    public void setAllowMutating(boolean allowMutating) {
      this.allowMutating = allowMutating;
    }
  }

  public static class Mcp {
    private int maxServers = 64;
    private String requestStateSecret;

    public int getMaxServers() {
      return maxServers;
    }

    public void setMaxServers(int maxServers) {
      this.maxServers = maxServers;
    }

    public String getRequestStateSecret() {
      return requestStateSecret;
    }

    public void setRequestStateSecret(String requestStateSecret) {
      this.requestStateSecret = requestStateSecret;
    }
  }

  public static class Spec {
    private List<String> allowedHosts = new ArrayList<>();
    private int maxRedirects = 3;
    private Duration timeout = Duration.ofSeconds(10);
    private int maxBytes = 8 * 1024 * 1024;

    public List<String> getAllowedHosts() {
      return allowedHosts;
    }

    public void setAllowedHosts(List<String> allowedHosts) {
      this.allowedHosts = allowedHosts;
    }

    public int getMaxRedirects() {
      return maxRedirects;
    }

    public void setMaxRedirects(int maxRedirects) {
      this.maxRedirects = maxRedirects;
    }

    public Duration getTimeout() {
      return timeout;
    }

    public void setTimeout(Duration timeout) {
      this.timeout = timeout;
    }

    public int getMaxBytes() {
      return maxBytes;
    }

    public void setMaxBytes(int maxBytes) {
      this.maxBytes = maxBytes;
    }
  }

  public static class RateLimit {
    private int capacity = 20;
    private int refillPerSecond = 20;
    private Duration ttl = Duration.ofHours(1);
    private boolean failOpen = false;

    public int getCapacity() {
      return capacity;
    }

    public void setCapacity(int capacity) {
      this.capacity = capacity;
    }

    public int getRefillPerSecond() {
      return refillPerSecond;
    }

    public void setRefillPerSecond(int refillPerSecond) {
      this.refillPerSecond = refillPerSecond;
    }

    public Duration getTtl() {
      return ttl;
    }

    public void setTtl(Duration ttl) {
      this.ttl = ttl;
    }

    public boolean isFailOpen() {
      return failOpen;
    }

    public void setFailOpen(boolean failOpen) {
      this.failOpen = failOpen;
    }
  }

  public static class Security {
    private boolean enabled = true;
    private String jwtSecret;
    private List<String> allowedOrigins = new ArrayList<>();

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      this.enabled = enabled;
    }

    public String getJwtSecret() {
      return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
      this.jwtSecret = jwtSecret;
    }

    public List<String> getAllowedOrigins() {
      return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
      this.allowedOrigins = allowedOrigins;
    }
  }

  public static class Dev {
    private String tenantId;
    private String agentId;
    private List<String> scopes = new ArrayList<>();

    public String getTenantId() {
      return tenantId;
    }

    public void setTenantId(String tenantId) {
      this.tenantId = tenantId;
    }

    public String getAgentId() {
      return agentId;
    }

    public void setAgentId(String agentId) {
      this.agentId = agentId;
    }

    public List<String> getScopes() {
      return scopes;
    }

    public void setScopes(List<String> scopes) {
      this.scopes = scopes;
    }
  }

  public static class Credential {
    private String kind = "BEARER";
    private String parameterName = "Authorization";
    private String secret;

    public String getKind() {
      return kind;
    }

    public void setKind(String kind) {
      this.kind = kind;
    }

    public String getParameterName() {
      return parameterName;
    }

    public void setParameterName(String parameterName) {
      this.parameterName = parameterName;
    }

    public String getSecret() {
      return secret;
    }

    public void setSecret(String secret) {
      this.secret = secret;
    }
  }
}
