package com.financemanager.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.financemanager.dto.ErrorResponse;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every exception into an {@link ErrorResponse} with the right status code. */
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Errors raised on purpose by the services. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex) {
        return respond(ex.getStatus(), ex.getMessage());
    }

    /** Failed login. The message does not reveal whether the username exists. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthentication(AuthenticationException ex) {
        return respond(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    /** Login could not be checked, for example because the database is down. Not the user's mistake. */
    @ExceptionHandler(InternalAuthenticationServiceException.class)
    public ResponseEntity<Object> handleLoginFailure(InternalAuthenticationServiceException ex) {
        return handleUnexpected(ex);
    }

    /** Two requests at once broke a unique or foreign key constraint. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex) {
        return respond(HttpStatus.CONFLICT, "The request conflicts with existing data");
    }

    /** Anything unexpected: logged in full, but not shown to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(status, joinMessages(ex.getBindingResult().getAllErrors()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(status, joinMessages(ex.getAllErrors()));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.getCause() instanceof InvalidFormatException cause && !cause.getPath().isEmpty()) {
            String field = cause.getPath().get(cause.getPath().size() - 1).getFieldName();
            return respond(status, "Invalid value for '" + field + "'" + expected(cause.getTargetType()));
        }
        return respond(status, "Request body is missing or is not valid JSON");
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName() : "parameter";
        return respond(status, "Invalid value for '" + name + "'" + expected(ex.getRequiredType()));
    }

    /** Remaining Spring MVC errors, such as an unknown URL or an unsupported method. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> response = respond(status, HttpStatus.valueOf(status.value()).getReasonPhrase());
        return ResponseEntity.status(status).headers(headers).body(response.getBody());
    }

    private static ResponseEntity<Object> respond(HttpStatusCode status, String message) {
        String reason = HttpStatus.valueOf(status.value()).getReasonPhrase();
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), reason, message));
    }

    private static String joinMessages(Iterable<? extends MessageSourceResolvable> errors) {
        StringBuilder message = new StringBuilder();
        for (MessageSourceResolvable error : errors) {
            message.append(message.isEmpty() ? "" : "; ").append(error.getDefaultMessage());
        }
        return message.toString();
    }

    private static String expected(Class<?> type) {
        if (type == LocalDate.class) {
            return ": expected a date as YYYY-MM-DD";
        }
        if (type != null && type.isEnum()) {
            return ": expected one of " + Arrays.stream(type.getEnumConstants())
                    .map(Object::toString).collect(Collectors.joining(", "));
        }
        return ": expected a number";
    }
}
