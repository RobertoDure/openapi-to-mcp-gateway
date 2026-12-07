package io.mcpgateway.adapter.out.spec;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

class SsrfPolicyTest {

  private final SsrfPolicy policy = new SsrfPolicy(List.of("spec.example.test"), false);

  @Test
  void rejectsNonHttpSchemes() {
    assertThatThrownBy(() -> policy.validate(URI.create("file:///etc/passwd")))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validate(URI.create("gopher://spec.example.test/")))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  @Test
  void enforcesTheHostAllowList() {
    assertThatCode(() -> policy.validate(URI.create("https://spec.example.test/openapi.json")))
        .doesNotThrowAnyException();
    assertThatCode(() -> policy.validate(URI.create("https://api.spec.example.test/openapi.json")))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> policy.validate(URI.create("https://evil.example.test/openapi.json")))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  @Test
  void rejectsMetadataLoopbackAndPrivateAddresses() throws Exception {
    assertThatThrownBy(
            () -> policy.validateAddress(InetAddress.getByName("169.254.169.254"), "metadata"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validateAddress(InetAddress.getByName("127.0.0.1"), "loopback"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validateAddress(InetAddress.getByName("10.0.0.1"), "private"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(
            () -> policy.validateAddress(InetAddress.getByName("192.168.1.1"), "private"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validateAddress(InetAddress.getByName("100.64.0.1"), "cgnat"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validateAddress(InetAddress.getByName("::1"), "loopback6"))
        .isInstanceOf(UnsupportedSpecificationException.class);
    assertThatThrownBy(() -> policy.validateAddress(InetAddress.getByName("fd00::1"), "ula"))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  @Test
  void acceptsAPublicAddress() throws Exception {
    assertThatCode(() -> policy.validateAddress(InetAddress.getByName("93.184.216.34"), "example"))
        .doesNotThrowAnyException();
  }
}
