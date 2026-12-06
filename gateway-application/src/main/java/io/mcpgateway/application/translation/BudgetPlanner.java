package io.mcpgateway.application.translation;

import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.tool.ToolDescriptor;
import io.mcpgateway.domain.tool.ToolGroup;
import io.mcpgateway.domain.tool.ToolName;
import io.mcpgateway.domain.tool.ToolSurfaceMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Decides whether a flat tool list fits the token budget, and if not, groups operations by tag into
 * composite tools and turns on dynamic search.
 */
public final class BudgetPlanner {

  static final String SEARCH_TOOL_NAME = "search_operations";
  private static final int MAX_NAME_LENGTH = 64;

  private final JsonSchemaWriter schemaWriter;

  public BudgetPlanner(JsonSchemaWriter schemaWriter) {
    this.schemaWriter = schemaWriter;
  }

  public Plan plan(List<ToolDescriptor> tools, int tokenThreshold) {
    if (tokenThreshold < 1) {
      throw new IllegalArgumentException("tokenThreshold must be positive");
    }
    int flatTokens = estimate(tools);
    if (flatTokens <= tokenThreshold) {
      return new Plan(ToolSurfaceMode.FLAT, List.copyOf(tools), List.of(), false, flatTokens);
    }
    List<ToolGroup> groups = groupByTag(tools);
    List<ToolDescriptor> exposed = new ArrayList<>();
    for (ToolGroup group : groups) {
      exposed.add(composite(group));
    }
    exposed.add(searchTool());
    return new Plan(
        ToolSurfaceMode.GROUPED,
        List.copyOf(exposed),
        List.copyOf(groups),
        true,
        estimate(exposed));
  }

  /** Token estimate: ceil((name + description + schema length) / 4) per tool. */
  public int estimate(List<ToolDescriptor> tools) {
    int total = 0;
    for (ToolDescriptor tool : tools) {
      int chars =
          tool.name().value().length()
              + (tool.description() == null ? 0 : tool.description().length())
              + schemaWriter.write(tool.inputSchema()).length();
      total += (chars + 3) / 4;
    }
    return total;
  }

  List<ToolGroup> groupByTag(List<ToolDescriptor> tools) {
    Map<String, List<ToolDescriptor>> byTag = new LinkedHashMap<>();
    for (ToolDescriptor tool : tools) {
      String tag = tool.tags().isEmpty() ? "default" : tool.tags().get(0);
      byTag.computeIfAbsent(tag, ignored -> new ArrayList<>()).add(tool);
    }
    List<ToolGroup> groups = new ArrayList<>();
    Set<String> usedNames = new LinkedHashSet<>();
    for (Map.Entry<String, List<ToolDescriptor>> entry : byTag.entrySet()) {
      String base = "group_" + sanitize(entry.getKey());
      String name = base;
      int suffix = 2;
      while (!usedNames.add(name.toLowerCase(Locale.ROOT))) {
        name = truncate(base, MAX_NAME_LENGTH - 3) + "_" + suffix;
        suffix++;
      }
      String description =
          "Composite tool for operations tagged '"
              + entry.getKey()
              + "'. Choose an operation and pass its arguments object.";
      groups.add(new ToolGroup(name, description, entry.getValue()));
    }
    return groups;
  }

  private ToolDescriptor composite(ToolGroup group) {
    Map<String, SchemaNode> merged = new LinkedHashMap<>();
    Set<String> required = new LinkedHashSet<>();
    List<String> operationNames = new ArrayList<>();
    boolean mutating = false;
    for (ToolDescriptor tool : group.tools()) {
      operationNames.add(tool.name().value());
      mutating |= tool.mutating();
      if (tool.inputSchema() instanceof ObjectSchema object) {
        object.properties().forEach(merged::putIfAbsent);
        required.addAll(object.required());
      }
    }
    merged.remove("operation");
    merged.remove("arguments");
    SchemaNode operationProperty =
        new ScalarSchema(
            ScalarType.STRING,
            new SchemaMeta(
                null, "Operation to call", null, null, null, operationNames, false, false));
    Map<String, SchemaNode> properties = new LinkedHashMap<>();
    properties.put("operation", operationProperty);
    properties.put(
        "arguments",
        new ObjectSchema(
            merged,
            Set.of(),
            true,
            SchemaMeta.description("Arguments for the selected operation")));
    SchemaNode input =
        new ObjectSchema(
            properties, Set.of("operation"), true, SchemaMeta.description(group.description()));
    return new ToolDescriptor(
        ToolName.of(group.name()),
        "group:" + group.name(),
        group.description(),
        input,
        null,
        List.of(),
        mutating,
        Set.of(),
        group.name());
  }

  private ToolDescriptor searchTool() {
    SchemaNode input =
        new ObjectSchema(
            Map.of(
                "query",
                new ScalarSchema(
                    ScalarType.STRING,
                    SchemaMeta.description("Words to search operation names and descriptions"))),
            Set.of("query"),
            true,
            SchemaMeta.description("Search the grouped operations"));
    return new ToolDescriptor(
        ToolName.of(SEARCH_TOOL_NAME),
        "search",
        "Search the operations behind the composite tools",
        input,
        null,
        List.of(),
        false,
        Set.of(),
        null);
  }

  private static String sanitize(String raw) {
    String replaced =
        raw.replaceAll("[^A-Za-z0-9_-]", "_").replaceAll("_+", "_").replaceAll("^_+|_+$", "");
    if (replaced.isEmpty()) {
      replaced = "default";
    }
    return truncate(replaced, MAX_NAME_LENGTH - 6);
  }

  private static String truncate(String value, int max) {
    if (max <= 0) {
      return "";
    }
    return value.length() <= max ? value : value.substring(0, max);
  }

  /** The chosen surface, before it is mapped to plain result types. */
  public record Plan(
      ToolSurfaceMode mode,
      List<ToolDescriptor> tools,
      List<ToolGroup> groups,
      boolean searchEnabled,
      int estimatedTokens) {}
}
