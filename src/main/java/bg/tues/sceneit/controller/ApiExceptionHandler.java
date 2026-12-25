package bg.tues.sceneit.controller;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.service.ConflictException;
import bg.tues.sceneit.service.InvalidRegistrationException;
import bg.tues.sceneit.service.InvalidSearchQueryException;
import bg.tues.sceneit.service.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns known exceptions into HTTP status codes with a JSON error body.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String INVALID_REQUEST = "Request is invalid";
    private static final String UNREADABLE_BODY = "Request body is missing or not valid";
    private static final String INVALID_CREDENTIALS = "Invalid username or password";
    private static final String MISSING_PARAMETER = "Missing request parameter: ";
    private static final String INVALID_PARAMETER = "Invalid value for: ";
    private static final String ALREADY_EXISTS = "This already exists";
    private static final String UNEXPECTED_ERROR = "Something went wrong on our side";

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidRequest(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();
        String message = fieldError == null ? INVALID_REQUEST : fieldError.getDefaultMessage();
        return new ApiError(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleUnreadableBody() {
        return new ApiError(UNREADABLE_BODY);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleMissingParameter(MissingServletRequestParameterException exception) {
        return new ApiError(MISSING_PARAMETER + exception.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidParameter(MethodArgumentTypeMismatchException exception) {
        return new ApiError(INVALID_PARAMETER + exception.getName());
    }

    @ExceptionHandler({InvalidRegistrationException.class, InvalidSearchQueryException.class, DomainRuleException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidInput(RuntimeException exception) {
        return new ApiError(exception.getMessage());
    }

    // The cause is logged because the user only sees a generic message, and the log is the only trace of why.
    @ExceptionHandler(CatalogUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiError handleCatalogUnavailable(CatalogUnavailableException exception) {
        log.warn("Movie catalog call failed", exception);
        return new ApiError(exception.getMessage());
    }

    // One message for a wrong username and a wrong password, so the response does not reveal which usernames exist.
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleFailedLogin() {
        return new ApiError(INVALID_CREDENTIALS);
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(NotFoundException exception) {
        return new ApiError(exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleConflict(ConflictException exception) {
        return new ApiError(exception.getMessage());
    }

    // Two requests at the same moment can both pass a service check; the database then rejects the second one.
    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleDuplicate() {
        return new ApiError(ALREADY_EXISTS);
    }

    // Spring wraps a failure during login, such as a lost database, in an AuthenticationException. Without this
    // method it would look like a wrong password.
    @ExceptionHandler({Exception.class, InternalAuthenticationServiceException.class})
    public ResponseEntity<ApiError> handleOther(Exception exception) {
        if (exception instanceof ErrorResponse springError && springError.getStatusCode().is4xxClientError()) {
            return toResponse(springError);
        }
        log.error("Request failed unexpectedly", exception);
        return ResponseEntity.internalServerError().body(new ApiError(UNEXPECTED_ERROR));
    }

    // Requests that Spring itself rejects, for example an unknown path (404) or a wrong HTTP method (405).
    private ResponseEntity<ApiError> toResponse(ErrorResponse springError) {
        HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
        return ResponseEntity.status(status)
                .headers(springError.getHeaders())
                .body(new ApiError(status.getReasonPhrase()));
    }
}
