package io.mcpgateway.domain.policy;

import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.tool.ToolName;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Derives deterministic MCP tool names.
 *
 * <ol>
 *   <li>Use {@code operationId}, replacing invalid characters with underscore.
 *   <li>Otherwise derive from method and path.
 *   <li>Empty becomes {@code op_N}.
 *   <li>Collisions get a deterministic numeric suffix, after sorting by path then method.
 * </ol>
 */
public final class ToolNamePolicy {

  private static final int MAX_LENGTH = 64;

  /** Assigns names for every operation, keyed by {@link Operation#key()}. */
  public Map<String, ToolName> assign(List<Operation> operations) {
    List<Operation> sorted = new ArrayList<>(operations);
    sorted.sort(
        Comparator.comparing((Operation operation) -> operation.path().value())
            .thenComparing(operation -> operation.method().name()));

    Map<String, ToolName> assigned = new LinkedHashMap<>();
    Set<String> used = new HashSet<>();
    int ordinal = 0;
    for (Operation operation : sorted) {
      String base = baseName(operation, ordinal);
      String candidate = base;
      int suffix = 2;
      while (!used.add(candidate.toLowerCase(Locale.ROOT))) {
        String suffixText = "_" + suffix;
        candidate = truncate(base, MAX_LENGTH - suffixText.length()) + suffixText;
        suffix++;
      }
      assigned.put(operation.key(), ToolName.of(candidate));
      ordinal++;
    }
    return assigned;
  }

  /** The name one operation would get in isolation. */
  public ToolName derive(Operation operation, int ordinal) {
    return ToolName.of(truncate(baseName(operation, ordinal), MAX_LENGTH));
  }

  private static String baseName(Operation operation, int ordinal) {
    if (operation.operationId() != null && !operation.operationId().isBlank()) {
      String fromId = sanitize(operation.operationId());
      // An operationId that is present but sanitises to nothing is invalid, not absent.
      return fromId.isEmpty() ? "op_" + ordinal : fromId;
    }
    String derived = deriveFromPath(operation);
    return derived.isEmpty() ? "op_" + ordinal : derived;
  }

  private static String deriveFromPath(Operation operation) {
    String raw =
        operation.method().name().toLowerCase(Locale.ROOT) + "_" + operation.path().value();
    return sanitize(raw);
  }

  private static String sanitize(String raw) {
    if (raw == null) {
      return "";
    }
    String replaced = raw.replaceAll("[^A-Za-z0-9_-]", "_").replaceAll("_+", "_");
    replaced = replaced.replaceAll("^_+|_+$", "");
    return truncate(replaced, MAX_LENGTH);
  }

  private static String truncate(String value, int max) {
    if (max <= 0) {
      return "";
    }
    return value.length() <= max ? value : value.substring(0, max).replaceAll("_+$", "");
  }
}
