package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;
import java.util.ArrayList;
import java.util.List;

/** Returns a scripted neutral API. */
public final class FakeSpecParser implements SpecParser {

  private final List<ParsedApi> scripted = new ArrayList<>();
  private int next;

  public FakeSpecParser(ParsedApi first) {
    scripted.add(first);
  }

  public void thenReturn(ParsedApi api) {
    scripted.add(api);
  }

  @Override
  public ParsedApi parse(SpecDocument document) {
    ParsedApi api = scripted.get(Math.min(next, scripted.size() - 1));
    next++;
    return api;
  }
}
