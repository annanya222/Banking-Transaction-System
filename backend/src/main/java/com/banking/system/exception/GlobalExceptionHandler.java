
package com.banking.system.exception;

import com.banking.system.dto.ApiErrorResponse; 
import jakarta.servlet.http.HttpServletRequest; 

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity; 
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authentication.BadCredentialsException;


import com.banking.system.service.FailureRecordingService;
import com.banking.system.dto.TransactionRequest;
import java.time.LocalDateTime;
import org.springframework.security.access.AccessDeniedException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final FailureRecordingService failureRecordingService;

  public GlobalExceptionHandler(FailureRecordingService failureRecordingService){
    this.failureRecordingService = failureRecordingService;
}

    private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String message, HttpServletRequest request) {
        
        ApiErrorResponse errorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(errorResponse);
    }



    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleAccountNotFound(AccountNotFoundException ex, HttpServletRequest request) 
    {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler({ InvalidTransactionException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiErrorResponse> handleBadRequest(RuntimeException ex,HttpServletRequest request) 
    {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }


    @ExceptionHandler({AccountInactiveException.class, InsufficientBalanceException.class,DuplicateTransactionException.class,
            IllegalStateException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict( RuntimeException ex,HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request);
    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request ) {
        return buildResponse(HttpStatus.CONFLICT,"A conflicting transaction or database constraint was detected.",
                request);
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleLockingFailure(PessimisticLockingFailureException ex,HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT,
                "The account is currently being processed. Please retry the request.",
                request
        );
    }

   @ExceptionHandler(MethodArgumentNotValidException.class)
public ResponseEntity<ApiErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex,HttpServletRequest request) {

    String message = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .findFirst()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .orElse("Validation failed");

    String transactionId = "UNKNOWN";
    String sourceAccountId = null;
    String destinationAccountId = null;

    Object target = ex.getBindingResult().getTarget();

   if (target instanceof TransactionRequest transactionRequest) {
    transactionId = transactionRequest.transactionId();
    sourceAccountId = transactionRequest.sourceAccount();
    destinationAccountId = transactionRequest.destinationAccount();
  }

    try {
        failureRecordingService.recordFailure(
        transactionId,
        sourceAccountId,
        destinationAccountId,
        ex.getClass().getSimpleName(),
        message,
        "REJECTED"
);
    } catch (Exception recordingException) {
        log.error(
                "Failed to record rejected request | transactionId={} | errorCategory={}",
                transactionId,
                recordingException.getClass().getSimpleName()
        );
    }

    return buildResponse(HttpStatus.BAD_REQUEST, message, request);
}

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequestBody( HttpMessageNotReadableException ex,HttpServletRequest request) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request body or transaction type.",
                request
        );
    }

     @ExceptionHandler(ResponseStatusException.class)
         public ResponseEntity<ApiErrorResponse> handleResponseStatusException(ResponseStatusException ex, HttpServletRequest request) {
            HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
            return buildResponse(status, ex.getReason(), request);
        }


@ExceptionHandler(AuthorizationDeniedException.class)
public ResponseEntity<ApiErrorResponse> handleAuthorizationDenied(
        AuthorizationDeniedException ex,
        HttpServletRequest request) {

    return buildResponse(
            HttpStatus.FORBIDDEN,
            "You do not have permission to access this resource.",
            request
    );
}


@ExceptionHandler(AccessDeniedException.class)
public ResponseEntity<ApiErrorResponse> handleAccessDenied(
        AccessDeniedException ex,
        HttpServletRequest request) {

    return buildResponse(
            HttpStatus.FORBIDDEN,
            "You do not have permission to access this resource.",
            request
    );
}


@ExceptionHandler(BadCredentialsException.class)
public ResponseEntity<ApiErrorResponse> handleBadCredentials(
        BadCredentialsException ex,
        HttpServletRequest request) {

    return buildResponse(
            HttpStatus.UNAUTHORIZED,
            "Invalid email or password.",
            request
    );
}

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneralException(Exception ex,HttpServletRequest request) {
       log.error(
        "UNEXPECTED_APPLICATION_ERROR | method={} | uri={} | errorCategory={}",
        request.getMethod(),
        request.getRequestURI(),
        ex.getClass().getSimpleName(),
        ex
);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected internal error occurred.",
                request
        );
    }
}
