package io.mcpgateway.application.exception;

/** A failure the application can describe to its inbound adapters. */
public class ApplicationException extends RuntimeException {

  private final String code;
  private final int httpStatus;

  public ApplicationException(String code, String message, int httpStatus) {
    super(message);
    this.code = code;
    this.httpStatus = httpStatus;
  }

  public ApplicationException(String code, String message, int httpStatus, Throwable cause) {
    super(message, cause);
    this.code = code;
    this.httpStatus = httpStatus;
  }

  public String code() {
    return code;
  }

  public int httpStatus() {
    return httpStatus;
  }
}
