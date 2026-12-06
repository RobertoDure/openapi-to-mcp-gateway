package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.invocation.UpstreamResponse;

/** Perform the upstream HTTP call. Failure is a domain exception, never a library type. */
public interface UpstreamInvoker {

  UpstreamResponse invoke(UpstreamRequest request);
}
