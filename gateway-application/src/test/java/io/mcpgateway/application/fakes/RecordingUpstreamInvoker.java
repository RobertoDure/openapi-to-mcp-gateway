package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.invocation.UpstreamResponse;
import java.util.ArrayList;
import java.util.List;

/** Records requests and returns a scripted response. */
public final class RecordingUpstreamInvoker implements UpstreamInvoker {

  private final List<UpstreamRequest> requests = new ArrayList<>();
  private UpstreamResponse response =
      new UpstreamResponse(
          200,
          java.util.Map.of(),
          "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8),
          "application/json",
          3);

  @Override
  public UpstreamResponse invoke(UpstreamRequest request) {
    requests.add(request);
    return response;
  }

  public void respondWith(UpstreamResponse response) {
    this.response = response;
  }

  public List<UpstreamRequest> requests() {
    return List.copyOf(requests);
  }

  public UpstreamRequest lastRequest() {
    return requests.get(requests.size() - 1);
  }
}
