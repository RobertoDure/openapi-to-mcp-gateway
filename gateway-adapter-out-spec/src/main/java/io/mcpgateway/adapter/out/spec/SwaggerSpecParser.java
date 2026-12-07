package io.mcpgateway.adapter.out.spec;

import io.mcpgateway.adapter.out.spec.mapper.SchemaNodeMapper;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParameterLocation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.operation.SpecDocument;
import io.mcpgateway.domain.schema.SchemaNode;
import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** swagger-parser in, neutral model out. Library types stop at this class. */
public final class SwaggerSpecParser implements SpecParser {

  private final SchemaNodeMapper schemaMapper = new SchemaNodeMapper();

  @Override
  public ParsedApi parse(SpecDocument document) {
    ParseOptions options = new ParseOptions();
    options.setResolve(true);
    options.setResolveFully(true);
    SwaggerParseResult result = new OpenAPIParser().readContents(document.text(), null, options);
    OpenAPI api = result.getOpenAPI();
    if (api == null) {
      String messages =
          result.getMessages() == null ? "unparseable" : String.join("; ", result.getMessages());
      throw new UnsupportedSpecificationException("Invalid OpenAPI document: " + messages);
    }
    if (api.getPaths() == null || api.getPaths().isEmpty()) {
      throw new UnsupportedSpecificationException("Document contains no paths");
    }
    Map<String, SchemaNode> components = components(api.getComponents());
    Set<String> authHeaders = authHeaders(api.getComponents());
    List<Operation> operations = new ArrayList<>();
    api.getPaths()
        .forEach(
            (path, item) -> {
              if (item == null) {
                return;
              }
              for (Map.Entry<PathItem.HttpMethod, io.swagger.v3.oas.models.Operation> entry :
                  item.readOperationsMap().entrySet()) {
                io.swagger.v3.oas.models.Operation operation = entry.getValue();
                if (operation == null) {
                  continue;
                }
                operations.add(
                    operation(
                        path, entry.getKey(), operation, item, authHeaders, api.getComponents()));
              }
            });
    if (operations.isEmpty()) {
      throw new UnsupportedSpecificationException("Document contains no operations");
    }
    return new ParsedApi(
        api.getInfo() == null ? null : api.getInfo().getTitle(),
        api.getInfo() == null ? null : api.getInfo().getVersion(),
        baseUrl(api, document.finalUrl()),
        operations,
        components);
  }

  private Operation operation(
      String path,
      PathItem.HttpMethod method,
      io.swagger.v3.oas.models.Operation operation,
      PathItem pathItem,
      Set<String> authHeaders,
      Components components) {
    List<Parameter> parameters = new ArrayList<>();
    addParameters(parameters, pathItem.getParameters(), authHeaders, components);
    addParameters(parameters, operation.getParameters(), authHeaders, components);
    SchemaNode requestBody = requestBody(operation.getRequestBody(), components);
    Map<String, SchemaNode> responses = responses(operation.getResponses());
    Set<String> scopes = scopes(operation, components);
    String operationId = operation.getOperationId();
    return new Operation(
        operationId,
        HttpMethod.valueOf(method.name()),
        new PathTemplate(path),
        operation.getSummary(),
        operation.getDescription(),
        operation.getTags() == null ? List.of() : operation.getTags(),
        parameters,
        requestBody,
        responses,
        scopes,
        Boolean.TRUE.equals(operation.getDeprecated()));
  }

  private void addParameters(
      List<Parameter> target,
      List<io.swagger.v3.oas.models.parameters.Parameter> source,
      Set<String> authHeaders,
      Components components) {
    if (source == null) {
      return;
    }
    for (io.swagger.v3.oas.models.parameters.Parameter parameter : source) {
      io.swagger.v3.oas.models.parameters.Parameter resolved =
          resolveParameter(parameter, components);
      if (resolved == null || resolved.getName() == null) {
        continue;
      }
      ParameterLocation location =
          switch (resolved.getIn() == null ? "" : resolved.getIn()) {
            case "path" -> ParameterLocation.PATH;
            case "query" -> ParameterLocation.QUERY;
            case "header" -> ParameterLocation.HEADER;
            case "cookie" -> ParameterLocation.COOKIE;
            default -> null;
          };
      if (location == null) {
        continue;
      }
      // Credential-bearing parameters are removed from the tool surface.
      if (authHeaders.contains(resolved.getName().toLowerCase(Locale.ROOT))) {
        continue;
      }
      Schema<?> schema = resolved.getSchema();
      target.add(
          new Parameter(
              resolved.getName(),
              location,
              Boolean.TRUE.equals(resolved.getRequired()) || location == ParameterLocation.PATH,
              schemaMapper.map(schema)));
    }
  }

  private io.swagger.v3.oas.models.parameters.Parameter resolveParameter(
      io.swagger.v3.oas.models.parameters.Parameter parameter, Components components) {
    if (parameter == null) {
      return null;
    }
    if (parameter.get$ref() == null || components == null || components.getParameters() == null) {
      return parameter;
    }
    String name = parameter.get$ref().substring(parameter.get$ref().lastIndexOf('/') + 1);
    return components.getParameters().get(name);
  }

  private SchemaNode requestBody(RequestBody body, Components components) {
    if (body == null) {
      return null;
    }
    RequestBody resolved = body;
    if (body.get$ref() != null && components != null && components.getRequestBodies() != null) {
      String name = body.get$ref().substring(body.get$ref().lastIndexOf('/') + 1);
      resolved = components.getRequestBodies().get(name);
    }
    if (resolved == null || resolved.getContent() == null) {
      return null;
    }
    return schema(resolved.getContent());
  }

  private Map<String, SchemaNode> responses(
      io.swagger.v3.oas.models.responses.ApiResponses responses) {
    Map<String, SchemaNode> mapped = new LinkedHashMap<>();
    if (responses == null) {
      return mapped;
    }
    responses.forEach(
        (status, response) -> {
          if (response == null || response.getContent() == null) {
            return;
          }
          SchemaNode schema = schema(response.getContent());
          if (schema != null) {
            mapped.put(status, schema);
          }
        });
    return mapped;
  }

  private SchemaNode schema(Content content) {
    MediaType media = content.get("application/json");
    if (media == null) {
      media = content.values().stream().findFirst().orElse(null);
    }
    return media == null ? null : schemaMapper.map(media.getSchema());
  }

  private Set<String> scopes(io.swagger.v3.oas.models.Operation operation, Components components) {
    List<SecurityRequirement> requirements = operation.getSecurity();
    if (requirements == null) {
      return Set.of();
    }
    Set<String> scopes = new LinkedHashSet<>();
    for (SecurityRequirement requirement : requirements) {
      requirement.values().forEach(scopes::addAll);
    }
    return scopes;
  }

  private Map<String, SchemaNode> components(Components components) {
    Map<String, SchemaNode> mapped = new LinkedHashMap<>();
    if (components == null || components.getSchemas() == null) {
      return mapped;
    }
    components.getSchemas().forEach((name, schema) -> mapped.put(name, schemaMapper.map(schema)));
    return mapped;
  }

  private Set<String> authHeaders(Components components) {
    Set<String> names = new LinkedHashSet<>();
    names.add("authorization");
    if (components == null || components.getSecuritySchemes() == null) {
      return names;
    }
    components
        .getSecuritySchemes()
        .values()
        .forEach(
            scheme -> {
              if (scheme.getType() == SecurityScheme.Type.APIKEY && scheme.getName() != null) {
                names.add(scheme.getName().toLowerCase(Locale.ROOT));
              }
              if (scheme.getType() == SecurityScheme.Type.HTTP) {
                names.add("authorization");
              }
            });
    return names;
  }

  private String baseUrl(OpenAPI api, String specUrl) {
    if (api.getServers() != null && !api.getServers().isEmpty()) {
      Server server = api.getServers().get(0);
      String url = server.getUrl();
      if (url != null && !url.isBlank()) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
          return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        }
        if (url.startsWith("/")) {
          return origin(specUrl) + url;
        }
      }
    }
    if (specUrl == null || specUrl.isBlank() || specUrl.startsWith("inline:")) {
      throw new UnsupportedSpecificationException(
          "Specification has no servers and no fetch URL to derive one from");
    }
    return origin(specUrl);
  }

  private static String origin(String url) {
    try {
      URI uri = URI.create(url);
      int port = uri.getPort();
      return uri.getScheme() + "://" + uri.getHost() + (port > 0 ? ":" + port : "");
    } catch (RuntimeException e) {
      throw new UnsupportedSpecificationException("Cannot derive a base URL from " + url);
    }
  }
}
