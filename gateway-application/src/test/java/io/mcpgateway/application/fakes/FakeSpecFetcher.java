package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.domain.operation.SpecDocument;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Serves a fixed document and records requested URLs. */
public final class FakeSpecFetcher implements SpecFetcher {

  private final String body;
  private final List<String> urls = new ArrayList<>();

  public FakeSpecFetcher(String body) {
    this.body = body;
  }

  @Override
  public SpecDocument fetch(String url) {
    urls.add(url);
    return new SpecDocument(body.getBytes(StandardCharsets.UTF_8), "application/json", url);
  }

  public List<String> urls() {
    return List.copyOf(urls);
  }
}
