package com.algalyst.foundation.api;

import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {
  private static final Logger LOG = LoggerFactory.getLogger(ApiErrors.class);
  private final Clock clock;

  public ApiErrors(Clock clock) {
    this.clock = clock;
  }

  public record ErrorBody(String code, String message, String requestId, long timestamp) {}

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    return new ResponseEntity<>(error(status.value(), request), headers, status);
  }

  @ExceptionHandler(ApiFailure.class)
  ResponseEntity<ErrorBody> applicationFailure(ApiFailure failure, WebRequest request) {
    ResponseEntity.BodyBuilder response = ResponseEntity.status(failure.status());
    if (failure.retryAfterSeconds() > 0) {
      response.header(HttpHeaders.RETRY_AFTER, Long.toString(failure.retryAfterSeconds()));
    }
    return response.body(
        new ErrorBody(failure.code(), failure.getMessage(), requestId(request), clock.millis()));
  }

  @ExceptionHandler({ConcurrencyFailureException.class, DataIntegrityViolationException.class})
  ResponseEntity<ErrorBody> conflict(RuntimeException exception, WebRequest request) {
    return ResponseEntity.status(409).body(error(409, request));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<ErrorBody> invalid(IllegalArgumentException exception, WebRequest request) {
    return ResponseEntity.badRequest().body(error(400, request));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ErrorBody> unexpected(Exception exception, WebRequest request) {
    // Do not log exception messages, SQL, bodies or rejected values containing private data.
    LOG.error("Request {} failed ({})", requestId(request), exception.getClass().getSimpleName());
    return ResponseEntity.internalServerError().body(error(500, request));
  }

  private ErrorBody error(int status, WebRequest request) {
    String code =
        switch (status) {
          case 400, 422 -> "VALIDATION_ERROR";
          case 404 -> "NOT_FOUND";
          case 409 -> "CONFLICT";
          case 405 -> "METHOD_NOT_ALLOWED";
          case 415 -> "UNSUPPORTED_MEDIA_TYPE";
          default -> status >= 500 ? "INTERNAL_ERROR" : "REQUEST_REJECTED";
        };
    String message =
        switch (status) {
          case 400, 422 -> "The request is invalid.";
          case 404 -> "The requested resource is unavailable.";
          case 409 -> "The operation conflicts with the current state.";
          default -> "The request could not be completed.";
        };
    return new ErrorBody(code, message, requestId(request), clock.millis());
  }

  private String requestId(WebRequest request) {
    return (String) request.getAttribute(RequestIds.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
  }
}
