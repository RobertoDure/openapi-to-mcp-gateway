package io.mcpgateway.adapter.in.rest.error;

import io.mcpgateway.application.exception.ApplicationException;
import io.mcpgateway.domain.exception.DomainException;
import io.mcpgateway.domain.exception.RateLimitedException;
import io.mcpgateway.domain.exception.ToolNotFoundException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** RFC 7807 errors. Details never echo secrets or request bodies. */
@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(ToolNotFoundException.class)
  ProblemDetail toolNotFound(ToolNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "tool_not_found", exception.getMessage());
  }

  @ExceptionHandler(RateLimitedException.class)
  ProblemDetail rateLimited(RateLimitedException exception) {
    ProblemDetail problem =
        problem(HttpStatus.TOO_MANY_REQUESTS, "rate_limited", exception.getMessage());
    problem.setProperty("retryAfterMillis", exception.retryAfterMillis());
    return problem;
  }

  @ExceptionHandler(ApplicationException.class)
  ProblemDetail application(ApplicationException exception) {
    return problem(
        HttpStatus.valueOf(exception.httpStatus()), exception.code(), exception.getMessage());
  }

  @ExceptionHandler(DomainException.class)
  ProblemDetail domain(DomainException exception) {
    return problem(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ProblemDetail invalidBody(MethodArgumentNotValidException exception) {
    return problem(HttpStatus.BAD_REQUEST, "invalid_request", "Request body is invalid");
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ProblemDetail illegalArgument(IllegalArgumentException exception) {
    return problem(HttpStatus.BAD_REQUEST, "invalid_request", exception.getMessage());
  }

  private ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(status, detail == null ? code : detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setType(URI.create("https://openapi-mcp-gateway.dev/problems/" + code));
    problem.setProperty("code", code);
    return problem;
  }
}
