package io.mcpgateway.application.result;

import java.util.List;

/** A page of results, with enough metadata for a client to request the next one. */
public record PageResult<T>(List<T> items, int page, int size, long total) {

  public PageResult {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
