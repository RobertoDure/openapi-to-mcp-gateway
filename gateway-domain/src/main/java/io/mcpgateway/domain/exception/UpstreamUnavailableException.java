package io.mcpgateway.domain.exception;

/** The upstream could not be reached, or timed out. */
public final class UpstreamUnavailableException extends DomainException {

  public UpstreamUnavailableException(String message, Throwable cause) {
    super("upstream_unavailable", message, cause);
  }

  public UpstreamUnavailableException(String message) {
    super("upstream_unavailable", message);
  }
}
