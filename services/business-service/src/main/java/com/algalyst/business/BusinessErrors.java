package com.algalyst.business;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class BusinessErrors {
  record Body(String code, String message, String requestId, long timestamp) {}

  @ExceptionHandler(Exception.class)
  ResponseEntity<Body> error(Exception failure, HttpServletRequest request) {
    int status =
        failure instanceof ErrorResponse error
            ? error.getStatusCode().value()
            : failure instanceof DuplicateKeyException ? 409 : 500;
    String code =
        switch (status) {
          case 400 -> "VALIDATION_ERROR";
          case 401 -> "AUTH_REQUIRED";
          case 403 -> "FORBIDDEN";
          case 404 -> "NOT_FOUND";
          case 409 -> "CONFLICT";
          case 503 -> "IDENTITY_UNAVAILABLE";
          default -> status >= 500 ? "INTERNAL_ERROR" : "REQUEST_REJECTED";
        };
    return ResponseEntity.status(status)
        .body(
            new Body(
                code,
                "The request could not be completed.",
                (String) request.getAttribute("requestId"),
                System.currentTimeMillis()));
  }
}
