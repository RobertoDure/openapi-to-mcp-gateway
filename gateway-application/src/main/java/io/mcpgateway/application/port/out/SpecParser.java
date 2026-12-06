package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;

/** Parse a document into the neutral model. Library types stop here. */
public interface SpecParser {

  ParsedApi parse(SpecDocument document);
}
