package io.mcpgateway.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.tool.ToolName;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

class ToolNamePolicyPropertyTest {

  private final ToolNamePolicy policy = new ToolNamePolicy();

  @Property(tries = 200)
  void namesAreStableValidAndUnique(
      @ForAll @Size(min = 1, max = 40) List<@AlphaChars @Size(min = 0, max = 20) String> ids,
      @ForAll @IntRange(min = 0, max = 7) int method) {
    List<Operation> operations = new ArrayList<>();
    for (int i = 0; i < ids.size(); i++) {
      operations.add(
          new Operation(
              ids.get(i),
              HttpMethod.values()[method],
              new PathTemplate("/p/" + i),
              null,
              null,
              List.of(),
              List.of(),
              null,
              Map.of(),
              Set.of(),
              false));
    }
    Map<String, ToolName> first = policy.assign(operations);
    Map<String, ToolName> second = policy.assign(operations);
    assertThat(first).isEqualTo(second);
    Set<String> values = new HashSet<>();
    first
        .values()
        .forEach(
            name -> {
              assertThat(name.value()).matches("[A-Za-z0-9_-]{1,64}");
              assertThat(values.add(name.value().toLowerCase())).isTrue();
            });
  }
}
