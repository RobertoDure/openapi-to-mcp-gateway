package io.mcpgateway.application.translation;

import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.tool.ToolDescriptor;
import io.mcpgateway.domain.tool.ToolName;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds the exposed tool surface from normalised operations. */
public final class ToolSurfaceBuilder {

  private final ToolNamePolicy namePolicy;
  private final MutatingMethodPolicy mutatingPolicy;
  private final JsonSchemaWriter schemaWriter;
  private final BudgetPlanner budgetPlanner;

  public ToolSurfaceBuilder(
      ToolNamePolicy namePolicy,
      MutatingMethodPolicy mutatingPolicy,
      JsonSchemaWriter schemaWriter,
      BudgetPlanner budgetPlanner) {
    this.namePolicy = namePolicy;
    this.mutatingPolicy = mutatingPolicy;
    this.schemaWriter = schemaWriter;
    this.budgetPlanner = budgetPlanner;
  }

  public SurfacePlan build(List<Operation> operations, int tokenThreshold) {
    Map<String, ToolName> names = namePolicy.assign(operations);
    List<ToolDescriptor> flat = new ArrayList<>();
    Map<String, Operation> byKey = new LinkedHashMap<>();
    for (Operation operation : operations) {
      ToolName name = names.get(operation.key());
      flat.add(describe(operation, name));
      byKey.put(operation.key(), operation);
    }
    BudgetPlanner.Plan plan = budgetPlanner.plan(flat, tokenThreshold);
    return new SurfacePlan(
        plan.mode(),
        flat,
        plan.tools(),
        plan.groups(),
        plan.searchEnabled(),
        plan.estimatedTokens(),
        schemaWriter,
        byKey);
  }

  public ToolDescriptor describe(Operation operation, ToolName name) {
    return new ToolDescriptor(
        name,
        operation.key(),
        describeOperation(operation),
        inputSchema(operation),
        outputSchema(operation),
        operation.tags(),
        mutatingPolicy.isMutating(operation.method()),
        operation.requiredScopes(),
        null);
  }

  private SchemaNode inputSchema(Operation operation) {
    Map<String, SchemaNode> properties = new LinkedHashMap<>();
    Set<String> required = new LinkedHashSet<>();
    for (Parameter parameter : operation.parameters()) {
      properties.put(parameter.name(), parameter.schema());
      if (parameter.required()) {
        required.add(parameter.name());
      }
    }
    SchemaNode requestBody = operation.requestBody();
    if (requestBody instanceof ObjectSchema object) {
      object.properties().forEach(properties::putIfAbsent);
      required.addAll(object.required());
    } else if (requestBody != null) {
      properties.putIfAbsent("body", requestBody);
      required.add("body");
    }
    return new ObjectSchema(
        properties, required, true, SchemaMeta.description(describeOperation(operation)));
  }

  private SchemaNode outputSchema(Operation operation) {
    return operation.responses().entrySet().stream()
        .filter(entry -> entry.getKey().startsWith("2"))
        .map(Map.Entry::getValue)
        .findFirst()
        .orElse(null);
  }

  private static String describeOperation(Operation operation) {
    StringBuilder description = new StringBuilder();
    if (operation.summary() != null && !operation.summary().isBlank()) {
      description.append(operation.summary());
    }
    if (operation.description() != null
        && !operation.description().isBlank()
        && !operation.description().equals(operation.summary())) {
      if (!description.isEmpty()) {
        description.append("\n\n");
      }
      description.append(operation.description());
    }
    if (description.isEmpty()) {
      description.append(operation.method().name()).append(' ').append(operation.path().value());
    }
    if (operation.deprecated()) {
      description.append("\n\n(deprecated)");
    }
    return description.toString();
  }
}
