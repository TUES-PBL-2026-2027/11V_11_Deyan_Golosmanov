package bg.tues.sceneit.controller;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.service.EmailTakenException;
import bg.tues.sceneit.service.InvalidRegistrationException;
import bg.tues.sceneit.service.InvalidSearchQueryException;
import bg.tues.sceneit.service.UsernameTakenException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns known exceptions into HTTP status codes with a JSON error body.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String INVALID_REQUEST = "Request is invalid";
    private static final String UNREADABLE_BODY = "Request body is missing or is not valid JSON";
    private static final String INVALID_CREDENTIALS = "Invalid username or password";
    private static final String MISSING_PARAMETER = "Missing request parameter: ";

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

    @ExceptionHandler({InvalidRegistrationException.class, InvalidSearchQueryException.class})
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

    @ExceptionHandler({UsernameTakenException.class, EmailTakenException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleTaken(RuntimeException exception) {
        return new ApiError(exception.getMessage());
    }
}
