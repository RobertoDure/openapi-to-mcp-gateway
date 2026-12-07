package io.mcpgateway.adapter.out.spec;

import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * Rejects specification URLs that could reach the host, the metadata service, or a private network.
 * Pure and independently testable.
 */
public final class SsrfPolicy {

  private final List<String> allowedHosts;
  private final boolean allowPrivateAddresses;

  public SsrfPolicy(List<String> allowedHosts, boolean allowPrivateAddresses) {
    this.allowedHosts =
        allowedHosts == null
            ? List.of()
            : allowedHosts.stream().map(host -> host.toLowerCase(Locale.ROOT)).toList();
    this.allowPrivateAddresses = allowPrivateAddresses;
  }

  public void validate(URI uri) {
    if (uri == null || uri.getScheme() == null) {
      throw new UnsupportedSpecificationException("Spec URL is not absolute");
    }
    String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
    if (!scheme.equals("http") && !scheme.equals("https")) {
      throw new UnsupportedSpecificationException("Unsupported spec URL scheme: " + scheme);
    }
    String host = uri.getHost();
    if (host == null || host.isBlank()) {
      throw new UnsupportedSpecificationException("Spec URL has no host");
    }
    if (!allowedHosts.isEmpty() && !allowed(host.toLowerCase(Locale.ROOT))) {
      throw new UnsupportedSpecificationException("Host is not on the spec allow-list: " + host);
    }
  }

  public void validateAddress(InetAddress address, String host) {
    // Link-local (including the cloud metadata service) is never acceptable, even in
    // tests: the escape hatch is for loopback and site-local development servers only.
    if (address.isAnyLocalAddress()
        || address.isLinkLocalAddress()
        || address.isMulticastAddress()) {
      throw new UnsupportedSpecificationException(
          "Spec host resolves to a forbidden address: " + host);
    }
    if (allowPrivateAddresses) {
      return;
    }
    if (address.isLoopbackAddress() || address.isSiteLocalAddress()) {
      throw new UnsupportedSpecificationException(
          "Spec host resolves to a forbidden address: " + host);
    }
    if (address instanceof Inet4Address) {
      byte[] bytes = address.getAddress();
      int first = bytes[0] & 0xff;
      int second = bytes[1] & 0xff;
      if (first == 0
          || (first == 100 && second >= 64 && second <= 127)
          || (first == 169 && second == 254)
          || (first == 198 && (second == 18 || second == 19))) {
        throw new UnsupportedSpecificationException(
            "Spec host resolves to a reserved address: " + host);
      }
    }
    if (address instanceof Inet6Address) {
      byte[] bytes = address.getAddress();
      if ((bytes[0] & 0xfe) == 0xfc) {
        throw new UnsupportedSpecificationException(
            "Spec host resolves to a unique-local IPv6 address: " + host);
      }
    }
  }

  private boolean allowed(String host) {
    for (String allowed : allowedHosts) {
      if (host.equals(allowed) || host.endsWith("." + allowed)) {
        return true;
      }
    }
    return false;
  }
}
