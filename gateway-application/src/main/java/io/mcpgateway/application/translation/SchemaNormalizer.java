package io.mcpgateway.application.translation;

import io.mcpgateway.domain.schema.ArraySchema;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure normalisation over the neutral schema model: reference resolution, cycle and depth
 * detection, union flattening, nullable handling, and a root object guarantee.
 */
public final class SchemaNormalizer {

  public static final int DEFAULT_REF_DEPTH_CAP = 8;

  private final int refDepthCap;

  public SchemaNormalizer() {
    this(DEFAULT_REF_DEPTH_CAP);
  }

  public SchemaNormalizer(int refDepthCap) {
    if (refDepthCap < 1) {
      throw new IllegalArgumentException("refDepthCap must be positive");
    }
    this.refDepthCap = refDepthCap;
  }

  public NormalizedSchema normalize(SchemaNode root, Map<String, SchemaNode> components) {
    List<String> warnings = new ArrayList<>();
    Map<String, SchemaNode> safeComponents = components == null ? Map.of() : components;
    SchemaNode resolved = resolve(root, safeComponents, new ArrayDeque<>(), warnings);
    return new NormalizedSchema(resolved, List.copyOf(warnings));
  }

  private SchemaNode resolve(
      SchemaNode node,
      Map<String, SchemaNode> components,
      Deque<String> stack,
      List<String> warnings) {
    if (node instanceof SchemaRef ref) {
      if (stack.size() >= refDepthCap) {
        warnings.add("Reference depth cap reached at " + ref.pointer());
        return placeholder("Reference depth cap reached");
      }
      if (stack.contains(ref.pointer())) {
        warnings.add("Reference cycle detected at " + ref.pointer());
        return placeholder("Reference cycle detected");
      }
      String name = ref.pointer().substring(ref.pointer().lastIndexOf('/') + 1);
      SchemaNode target = components.get(name);
      if (target == null) {
        warnings.add("Unresolved reference " + ref.pointer());
        return new ObjectSchema(
            Map.of(),
            Set.of(),
            true,
            SchemaMeta.description("Unresolved reference " + ref.pointer()));
      }
      stack.push(ref.pointer());
      try {
        return resolve(target, components, stack, warnings);
      } finally {
        stack.pop();
      }
    }
    if (node instanceof ObjectSchema object) {
      Map<String, SchemaNode> properties = new LinkedHashMap<>();
      object
          .properties()
          .forEach(
              (name, schema) -> properties.put(name, resolve(schema, components, stack, warnings)));
      SchemaNode resolved =
          new ObjectSchema(
              properties,
              new LinkedHashSet<>(object.required()),
              object.additionalProperties(),
              object.meta());
      return object.meta().nullable() ? nullable(resolved) : resolved;
    }
    if (node instanceof ArraySchema array) {
      SchemaNode resolved =
          new ArraySchema(resolve(array.items(), components, stack, warnings), array.meta());
      return array.meta().nullable() ? nullable(resolved) : resolved;
    }
    if (node instanceof UnionSchema union) {
      List<SchemaNode> variants = new ArrayList<>();
      for (SchemaNode variant : union.variants()) {
        SchemaNode resolved = resolve(variant, components, stack, warnings);
        if (resolved instanceof UnionSchema nested) {
          variants.addAll(nested.variants());
        } else {
          variants.add(resolved);
        }
      }
      if (variants.isEmpty()) {
        variants.add(new ScalarSchema(ScalarType.ANY, SchemaMeta.empty()));
      }
      SchemaNode resolved = new UnionSchema(dedupe(variants), union.discriminator(), union.meta());
      if (union.meta().nullable() && !containsNull(variants)) {
        resolved = nullable(resolved);
      }
      return resolved;
    }
    ScalarSchema scalar = (ScalarSchema) node;
    return scalar.meta().nullable() && scalar.type() != ScalarType.NULL ? nullable(scalar) : scalar;
  }

  /** Takes the first element of a union whose shape can be represented, or ANY. */
  public SchemaNode ensureRootObject(SchemaNode node, List<String> warnings) {
    if (node instanceof ObjectSchema) {
      return node;
    }
    if (node instanceof UnionSchema union) {
      for (SchemaNode variant : union.variants()) {
        if (variant instanceof ObjectSchema) {
          warnings.add("Root schema was a union; using its object variant");
          return variant;
        }
      }
    }
    warnings.add("Root schema was not an object; wrapped as the body property");
    Map<String, SchemaNode> properties = new LinkedHashMap<>();
    properties.put("body", node);
    return new ObjectSchema(
        properties, Set.of("body"), true, SchemaMeta.description("Request body"));
  }

  private static SchemaNode nullable(SchemaNode node) {
    if (node instanceof UnionSchema union && containsNull(union.variants())) {
      return node;
    }
    List<SchemaNode> variants = new ArrayList<>();
    variants.add(node);
    variants.add(new ScalarSchema(ScalarType.NULL, SchemaMeta.empty()));
    return new UnionSchema(variants, null, node.meta().asNullable());
  }

  private static boolean containsNull(List<SchemaNode> variants) {
    return variants.stream()
        .anyMatch(
            variant -> variant instanceof ScalarSchema scalar && scalar.type() == ScalarType.NULL);
  }

  private static List<SchemaNode> dedupe(List<SchemaNode> variants) {
    List<SchemaNode> unique = new ArrayList<>();
    for (SchemaNode variant : variants) {
      if (!unique.contains(variant)) {
        unique.add(variant);
      }
    }
    return unique;
  }

  private static SchemaNode placeholder(String reason) {
    return new ObjectSchema(Map.of(), Set.of(), true, SchemaMeta.description(reason));
  }
}
