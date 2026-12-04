package io.mcpgateway.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.tool.ToolName;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ToolNamePolicyTest {

  private final ToolNamePolicy policy = new ToolNamePolicy();

  @Test
  void prefersOperationIdAndReplacesInvalidCharacters() {
    Operation operation = operation("Get Pet!", HttpMethod.GET, "/pets/{petId}");
    assertThat(policy.assign(List.of(operation)).get(operation.key()).value()).isEqualTo("Get_Pet");
  }

  @Test
  void derivesFromMethodAndPathWhenOperationIdIsAbsent() {
    Operation operation = operation(null, HttpMethod.POST, "/pets/{petId}/photo");
    assertThat(policy.assign(List.of(operation)).get(operation.key()).value())
        .isEqualTo("post_pets_petId_photo");
  }

  @Test
  void fallsBackToOpNumberWhenNothingUsableRemains() {
    Operation operation = operation("///", HttpMethod.GET, "/");
    assertThat(policy.assign(List.of(operation)).get(operation.key()).value()).isEqualTo("op_0");
  }

  @Test
  void uniquenessIsDeterministicAndSortedByPathThenMethod() {
    Operation a = operation("pets", HttpMethod.GET, "/pets");
    Operation b = operation("pets", HttpMethod.POST, "/pets");
    Operation c = operation("pets", HttpMethod.GET, "/pets/{id}");
    Map<String, ToolName> assigned = policy.assign(List.of(c, b, a));
    assertThat(assigned.get(a.key()).value()).isEqualTo("pets");
    assertThat(assigned.get(b.key()).value()).isEqualTo("pets_2");
    assertThat(assigned.get(c.key()).value()).isEqualTo("pets_3");
  }

  @Test
  void repeatedAssignmentIsByteIdentical() {
    List<Operation> operations =
        List.of(
            operation("pets", HttpMethod.GET, "/pets"),
            operation("pets", HttpMethod.POST, "/pets"),
            operation(null, HttpMethod.DELETE, "/pets/{id}"));
    assertThat(policy.assign(operations)).isEqualTo(policy.assign(operations));
  }

  @Test
  void longNamesAreTruncatedToTheCapAndStayUnique() {
    Operation a = operation("x".repeat(80), HttpMethod.GET, "/a");
    Operation b = operation("x".repeat(80), HttpMethod.GET, "/b");
    Map<String, ToolName> assigned = policy.assign(List.of(a, b));
    assertThat(assigned.values())
        .allSatisfy(name -> assertThat(name.value()).hasSizeLessThanOrEqualTo(64));
    assertThat(assigned.get(a.key())).isNotEqualTo(assigned.get(b.key()));
  }

  private static Operation operation(String operationId, HttpMethod method, String path) {
    return new Operation(
        operationId,
        method,
        new PathTemplate(path),
        null,
        null,
        List.of(),
        List.of(),
        null,
        Map.of(),
        Set.of(),
        false);
  }
}
