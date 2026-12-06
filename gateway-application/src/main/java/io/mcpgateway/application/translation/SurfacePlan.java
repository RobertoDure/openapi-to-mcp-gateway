package io.mcpgateway.application.translation;

import io.mcpgateway.application.result.ToolGroupView;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.application.result.ToolView;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.tool.ToolDescriptor;
import io.mcpgateway.domain.tool.ToolGroup;
import io.mcpgateway.domain.tool.ToolSurfaceMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A built surface that can both render itself and resolve an incoming tool call. */
public final class SurfacePlan {

  private final ToolSurfaceMode mode;
  private final List<ToolDescriptor> flatTools;
  private final List<ToolDescriptor> exposedTools;
  private final List<ToolGroup> groups;
  private final boolean searchEnabled;
  private final int estimatedTokens;
  private final JsonSchemaWriter schemaWriter;
  private final Map<String, Operation> operationsByKey;
  private final Map<String, io.mcpgateway.domain.schema.SchemaNode> inputSchemasByKey;

  SurfacePlan(
      ToolSurfaceMode mode,
      List<ToolDescriptor> flatTools,
      List<ToolDescriptor> exposedTools,
      List<ToolGroup> groups,
      boolean searchEnabled,
      int estimatedTokens,
      JsonSchemaWriter schemaWriter,
      Map<String, Operation> operationsByKey) {
    this.mode = mode;
    this.flatTools = List.copyOf(flatTools);
    this.exposedTools = List.copyOf(exposedTools);
    this.groups = List.copyOf(groups);
    this.searchEnabled = searchEnabled;
    this.estimatedTokens = estimatedTokens;
    this.schemaWriter = schemaWriter;
    this.operationsByKey = Map.copyOf(operationsByKey);
    Map<String, io.mcpgateway.domain.schema.SchemaNode> schemas = new LinkedHashMap<>();
    for (ToolDescriptor tool : flatTools) {
      schemas.put(tool.operationKey(), tool.inputSchema());
    }
    this.inputSchemasByKey = Map.copyOf(schemas);
  }

  /** The normalised input schema of one operation, for argument validation. */
  public io.mcpgateway.domain.schema.SchemaNode inputSchemaFor(String operationKey) {
    return inputSchemasByKey.get(operationKey);
  }

  public ToolSurfaceMode mode() {
    return mode;
  }

  public List<ToolDescriptor> exposedTools() {
    return exposedTools;
  }

  public int estimatedTokens() {
    return estimatedTokens;
  }

  public ToolListView view() {
    List<ToolView> tools = new ArrayList<>();
    for (ToolDescriptor tool : exposedTools) {
      tools.add(
          new ToolView(
              tool.name().value(),
              tool.description(),
              schemaWriter.toMap(tool.inputSchema()),
              tool.mutating(),
              tool.tags(),
              tool.group(),
              tool.requiredScopes()));
    }
    List<ToolGroupView> groupViews = new ArrayList<>();
    for (ToolGroup group : groups) {
      List<String> members = group.tools().stream().map(tool -> tool.name().value()).toList();
      groupViews.add(new ToolGroupView(group.name(), group.description(), members));
    }
    return new ToolListView(mode.name(), tools, groupViews, searchEnabled, estimatedTokens);
  }

  /** Resolves a call to the operation it addresses, or to the search tool. */
  public Optional<ResolvedCall> resolve(String toolName, Map<String, Object> rawArguments) {
    Map<String, Object> arguments = rawArguments == null ? Map.of() : rawArguments;
    if (searchEnabled && BudgetPlanner.SEARCH_TOOL_NAME.equals(toolName)) {
      return Optional.of(ResolvedCall.search(arguments));
    }
    if (mode == ToolSurfaceMode.FLAT) {
      return findExposed(toolName)
          .map(tool -> ResolvedCall.operation(operationsByKey.get(tool.operationKey()), arguments));
    }
    Optional<ToolDescriptor> composite = findExposed(toolName);
    if (composite.isEmpty()) {
      return Optional.empty();
    }
    Object selected = arguments.get("operation");
    if (!(selected instanceof String operationName)) {
      return Optional.empty();
    }
    Optional<ToolDescriptor> flat =
        flatTools.stream().filter(tool -> tool.name().value().equals(operationName)).findFirst();
    if (flat.isEmpty()) {
      return Optional.empty();
    }
    Map<String, Object> inner = new LinkedHashMap<>();
    Object nested = arguments.get("arguments");
    if (nested instanceof Map<?, ?> map) {
      map.forEach((key, value) -> inner.put(String.valueOf(key), value));
    }
    return Optional.of(
        ResolvedCall.operation(operationsByKey.get(flat.get().operationKey()), inner));
  }

  /** Search results for {@code search_operations}, as plain maps. */
  public List<Map<String, Object>> search(String query) {
    String needle = query == null ? "" : query.toLowerCase(java.util.Locale.ROOT);
    List<Map<String, Object>> results = new ArrayList<>();
    for (ToolDescriptor tool : flatTools) {
      String haystack =
          (tool.name().value() + " " + (tool.description() == null ? "" : tool.description()))
              .toLowerCase(java.util.Locale.ROOT);
      if (needle.isEmpty() || haystack.contains(needle)) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", tool.name().value());
        result.put("description", tool.description());
        result.put("tags", tool.tags());
        results.add(result);
      }
      if (results.size() == 10) {
        break;
      }
    }
    return List.copyOf(results);
  }

  private Optional<ToolDescriptor> findExposed(String toolName) {
    return exposedTools.stream().filter(tool -> tool.name().value().equals(toolName)).findFirst();
  }

  /** What a tool call actually addresses. */
  public record ResolvedCall(Operation operation, Map<String, Object> arguments, boolean search) {

    public ResolvedCall {
      arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
    }

    static ResolvedCall operation(Operation operation, Map<String, Object> arguments) {
      if (operation == null) {
        throw new IllegalArgumentException("No operation for the resolved call");
      }
      return new ResolvedCall(operation, arguments, false);
    }

    static ResolvedCall search(Map<String, Object> arguments) {
      return new ResolvedCall(null, arguments, true);
    }
  }
}
