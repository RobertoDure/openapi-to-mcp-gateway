package io.mcpgateway.application.result;

import java.util.List;
import java.util.UUID;

/** What changed when a specification was re-imported. */
public record RefreshReport(
    UUID gatewayId, String specHash, List<String> added, List<String> removed, int unchanged) {

  public RefreshReport {
    added = added == null ? List.of() : List.copyOf(added);
    removed = removed == null ? List.of() : List.copyOf(removed);
  }
}
