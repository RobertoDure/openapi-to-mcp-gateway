package io.mcpgateway.domain.policy;

import io.mcpgateway.domain.invocation.ShapedContent;
import io.mcpgateway.domain.invocation.TruncationHint;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

/**
 * A pure function from status, content type, body size, and caps to a shaped result. No I/O, no
 * logging: the kind of logic a twenty-row table test covers in a millisecond.
 */
public final class ResultShapingPolicy {

  private static final byte[] EMPTY = new byte[0];

  public ShapedContent shape(int status, String contentType, byte[] body, ShapingLimits limits) {
    byte[] bytes = body == null ? EMPTY : body;
    String type =
        contentType == null || contentType.isBlank() ? "application/octet-stream" : contentType;
    String lower = type.toLowerCase(Locale.ROOT);
    boolean binary =
        !(lower.startsWith("text/")
            || lower.contains("json")
            || lower.contains("xml")
            || lower.contains("javascript")
            || lower.contains("yaml")
            || lower.contains("x-www-form-urlencoded"));
    boolean error = status >= 400;
    int cap = error ? limits.maxErrorBodyBytes() : limits.maxBodyBytes();
    boolean truncated = bytes.length > cap;
    byte[] kept = truncated ? utf8Prefix(bytes, cap) : bytes;
    String text =
        binary
            ? Base64.getEncoder().encodeToString(kept)
            : new String(kept, StandardCharsets.UTF_8);
    TruncationHint hint =
        truncated
            ? TruncationHint.MAX_BYTES
            : (binary ? TruncationHint.BINARY_BASE64 : TruncationHint.NONE);
    return new ShapedContent(status, type, text, bytes.length, truncated, error, binary, hint);
  }

  private static byte[] utf8Prefix(byte[] bytes, int max) {
    if (bytes.length <= max) {
      return bytes;
    }
    int end = max;
    while (end > 0 && (bytes[end] & 0xC0) == 0x80) {
      end--;
    }
    return Arrays.copyOf(bytes, end);
  }
}
