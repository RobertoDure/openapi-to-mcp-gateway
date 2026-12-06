package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.SchemaNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns a normalised operation plus arguments into a framework-free request. */
public final class UpstreamRequestFactory {

  private static final String[] NO_EXTRA = new String[0];

  public UpstreamRequest create(
      Operation operation, String baseUrl, Map<String, Object> arguments, Duration timeout) {
    Map<String, Object> args = arguments == null ? Map.of() : arguments;
    Map<String, String> pathValues = new LinkedHashMap<>();
    Map<String, String> headers = new LinkedHashMap<>();
    List<String> query = new ArrayList<>();
    List<String> cookies = new ArrayList<>();
    java.util.Set<String> consumed = new java.util.LinkedHashSet<>();

    for (Parameter parameter : operation.parameters()) {
      Object raw = args.get(parameter.name());
      if (raw == null) {
        continue;
      }
      consumed.add(parameter.name());
      String text = stringify(raw);
      switch (parameter.location()) {
        case PATH -> pathValues.put(parameter.name(), text);
        case QUERY -> query.add(encode(parameter.name()) + "=" + encode(text));
        case HEADER -> headers.put(parameter.name(), text);
        case COOKIE -> cookies.add(parameter.name() + "=" + text);
      }
    }

    byte[] body = buildBody(operation.requestBody(), args, consumed);
    if (body.length > 0) {
      headers.putIfAbsent("Content-Type", "application/json");
    }
    if (!cookies.isEmpty()) {
      headers.put("Cookie", String.join("; ", cookies));
    }

    String url = joinUrl(baseUrl, operation.path().render(pathValues));
    if (!query.isEmpty()) {
      url = url + (url.contains("?") ? "&" : "?") + String.join("&", query);
    }
    return new UpstreamRequest(operation.method().name(), url, headers, body, timeout);
  }

  private byte[] buildBody(
      SchemaNode requestBody, Map<String, Object> args, java.util.Set<String> consumed) {
    if (requestBody == null) {
      return new byte[0];
    }
    if (requestBody instanceof ObjectSchema object) {
      Map<String, Object> body = new LinkedHashMap<>();
      for (String property : object.properties().keySet()) {
        if (args.containsKey(property)) {
          body.put(property, args.get(property));
          consumed.add(property);
        }
      }
      return body.isEmpty() ? new byte[0] : JsonWriter.write(body).getBytes(StandardCharsets.UTF_8);
    }
    if (args.containsKey("body")) {
      consumed.add("body");
      return JsonWriter.write(args.get("body")).getBytes(StandardCharsets.UTF_8);
    }
    return new byte[0];
  }

  private static String joinUrl(String baseUrl, String path) {
    String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    String suffix = path.startsWith("/") ? path : "/" + path;
    return base + suffix;
  }

  private static String stringify(Object value) {
    if (value instanceof Collection<?> collection) {
      List<String> parts = new ArrayList<>();
      collection.forEach(item -> parts.add(String.valueOf(item)));
      return String.join(",", parts);
    }
    return String.valueOf(value);
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }
}
