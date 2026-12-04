package io.mcpgateway.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.domain.invocation.ShapedContent;
import io.mcpgateway.domain.invocation.TruncationHint;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ResultShapingPolicyTest {

  private final ResultShapingPolicy policy = new ResultShapingPolicy();
  private final ShapingLimits limits = new ShapingLimits(16, 8);

  @Test
  void passesThroughSmallText() {
    ShapedContent shaped =
        policy.shape(200, "text/plain", "hello".getBytes(StandardCharsets.UTF_8), limits);
    assertThat(shaped.text()).isEqualTo("hello");
    assertThat(shaped.error()).isFalse();
    assertThat(shaped.truncated()).isFalse();
    assertThat(shaped.hint()).isEqualTo(TruncationHint.NONE);
  }

  @Test
  void truncatesAtUtf8Boundary() {
    String text = "\u20ac\u20ac\u20ac\u20ac\u20ac\u20ac"; // six 3-byte chars, 18 bytes
    ShapedContent shaped =
        policy.shape(200, "text/plain", text.getBytes(StandardCharsets.UTF_8), limits);
    assertThat(shaped.truncated()).isTrue();
    assertThat(shaped.text().getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(16);
    assertThat(shaped.text()).doesNotContain("\uFFFD");
  }

  @Test
  void base64EncodesBinary() {
    ShapedContent shaped = policy.shape(200, "image/png", new byte[] {1, 2, 3}, limits);
    assertThat(shaped.binary()).isTrue();
    assertThat(shaped.text()).isEqualTo("AQID");
    assertThat(shaped.hint()).isEqualTo(TruncationHint.BINARY_BASE64);
  }

  @Test
  void errorsUseTheErrorCapAndStayErrors() {
    ShapedContent shaped =
        policy.shape(
            500,
            "application/json",
            "0123456789abcdefghij".getBytes(StandardCharsets.UTF_8),
            limits);
    assertThat(shaped.error()).isTrue();
    assertThat(shaped.truncated()).isTrue();
    assertThat(shaped.text()).isEqualTo("01234567");
    assertThat(shaped.hint()).isEqualTo(TruncationHint.MAX_BYTES);
  }

  @Test
  void nullBodyAndTypeAreTolerated() {
    ShapedContent shaped = policy.shape(204, null, null, limits);
    assertThat(shaped.text()).isEmpty();
    assertThat(shaped.contentType()).isEqualTo("application/octet-stream");
    assertThat(shaped.originalByteLength()).isZero();
  }

  static Stream<Arguments> table() {
    return Stream.of(
        Arguments.of(200, "application/json", "{\"a\":1}", false, false),
        Arguments.of(201, "application/json", "\"quoted\"", false, false),
        Arguments.of(400, "application/json", "{\"error\":1}", true, true),
        Arguments.of(401, "text/plain", "no", true, false),
        Arguments.of(403, "text/plain", "forbidden", true, true),
        Arguments.of(404, "text/plain", "missing", true, false),
        Arguments.of(429, "text/plain", "slow", true, false),
        Arguments.of(500, "text/html", "<html>boom</html>", true, true),
        Arguments.of(502, "text/plain", "bad gateway", true, true),
        Arguments.of(200, "text/xml", "<ok/>", false, false),
        Arguments.of(200, "application/xml", "<ok/>", false, false),
        Arguments.of(200, "application/yaml", "a: 1", false, false),
        Arguments.of(200, "text/event-stream", "data: x", false, false),
        Arguments.of(200, "application/octet-stream", "abc", false, false),
        Arguments.of(204, "text/plain", "", false, false),
        Arguments.of(200, "text/plain", "0123456789abcdefghij", false, true));
  }

  @ParameterizedTest
  @MethodSource("table")
  void tableOfStatusesAndTypes(
      int status, String type, String body, boolean error, boolean truncated) {
    ShapedContent shaped =
        policy.shape(status, type, body.getBytes(StandardCharsets.UTF_8), limits);
    assertThat(shaped.error()).isEqualTo(error);
    assertThat(shaped.truncated()).isEqualTo(truncated);
  }
}
