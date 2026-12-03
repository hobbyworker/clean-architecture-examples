package com.example.todo.web;

import com.example.todo.domain.InvalidTitle;
import com.example.todo.web.ApiModels.DetailBody;
import com.example.todo.web.ApiModels.ErrorBody;
import com.example.todo.web.ApiModels.ErrorDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Every error as the API answers it: 400 with an error code for a bad request, as openapi.yaml says. */
@RestControllerAdvice
public final class ApiErrors {

    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(InvalidRequest.class)
    ResponseEntity<ErrorBody> invalidRequest(InvalidRequest error) {
        return badRequest("invalid_request", error.getMessage());
    }

    @ExceptionHandler(InvalidTitle.class)
    ResponseEntity<ErrorBody> invalidTitle(InvalidTitle error) {
        return badRequest("invalid_title", error.getMessage());
    }

    /** A body Spring cannot read as a JSON object: not JSON, not an object, or not sent as JSON. */
    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ErrorBody> unreadableBody(Exception error) {
        return badRequest("invalid_request", "body: Input should be a JSON object, sent as application/json");
    }

    /**
     * Spring's own answers, such as 404 for a path the API does not have or 405 for a method a route does not take,
     * in the form the other servers in this repository give them: {"detail": "Not Found"}. Anything else is a bug.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> other(Exception error) {
        if (error instanceof ErrorResponse refusal) {
            HttpStatus status = HttpStatus.valueOf(refusal.getStatusCode().value());
            return ResponseEntity.status(status).headers(refusal.getHeaders()).contentType(MediaType.APPLICATION_JSON)
                    .body(new DetailBody(status.getReasonPhrase()));
        }
        log.error("Unexpected error", error);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.TEXT_PLAIN)
                .body("Internal Server Error");
    }

    private static ResponseEntity<ErrorBody> badRequest(String code, String message) {
        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(new ErrorDetail(code, message)));
    }
}
