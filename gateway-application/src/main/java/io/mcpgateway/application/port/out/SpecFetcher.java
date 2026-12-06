package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.operation.SpecDocument;

/** Retrieve a specification document safely (the SSRF guard lives in the implementation). */
public interface SpecFetcher {

  SpecDocument fetch(String url);
}
