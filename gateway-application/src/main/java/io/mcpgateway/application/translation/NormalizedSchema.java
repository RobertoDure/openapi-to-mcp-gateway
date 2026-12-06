package io.mcpgateway.application.translation;

import io.mcpgateway.domain.schema.SchemaNode;
import java.util.List;

/** A normalised schema plus the non-fatal problems found on the way. */
public record NormalizedSchema(SchemaNode schema, List<String> warnings) {

  public NormalizedSchema {
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }
}
