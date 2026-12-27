package de.kirillmrotzek.legalflow.exception;

import de.kirillmrotzek.legalflow.enums.ContractStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void handleContractNotFound_shouldReturn404() {

        ContractNotFoundException exception =
                new ContractNotFoundException(999L);

        ResponseEntity<ErrorResponse> response =
                handler.handleContractNotFound(exception);

        assertEquals(404, response.getStatusCode().value());

        assertNotNull(response.getBody());

        assertEquals(404, response.getBody().getStatus());

        assertEquals(
                "Contract with id 999 not found",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleValidationException_shouldReturn400() {

        BindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "contractRequest");

        bindingResult.addError(
                new FieldError(
                        "contractRequest",
                        "title",
                        "must not be blank"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "contractRequest",
                        "contractNumber",
                        "must not be blank"
                )
        );

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ValidationErrorResponse> response =
                handler.handleValidationException(exception);

        assertEquals(400, response.getStatusCode().value());

        assertNotNull(response.getBody());

        assertEquals(400, response.getBody().getStatus());

        assertEquals(
                List.of(
                        "title: must not be blank",
                        "contractNumber: must not be blank"
                ),
                response.getBody().getErrors()
        );
    }

    @Test
    void handleTypeMismatch_shouldReturn400() {

        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "INVALID",
                        ContractStatus.class,
                        "status",
                        null,
                        new IllegalArgumentException()
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleTypeMismatch(exception);

        assertEquals(400, response.getStatusCode().value());

        assertNotNull(response.getBody());

        assertEquals(400, response.getBody().getStatus());

        assertEquals(
                "Invalid value 'INVALID' for parameter 'status'",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleUnexpectedException_shouldReturn500WithoutExposingInternalDetails() {

        RuntimeException exception =
                new RuntimeException("database password leaked");

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpectedException(exception);

        assertEquals(500, response.getStatusCode().value());

        assertNotNull(response.getBody());

        assertEquals(500, response.getBody().getStatus());

        assertEquals(
                "An unexpected error occurred",
                response.getBody().getMessage()
        );

        assertFalse(
                response.getBody().getMessage().contains("database password leaked")
        );
    }

    @Test
    void handleAccessDenied_shouldReturn403() {

        AccessDeniedException exception =
                new AccessDeniedException("Insufficient permissions");

        ResponseEntity<ErrorResponse> response =
                handler.handleAccessDenied(exception);

        assertEquals(403, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().getStatus());
        assertEquals("Access denied", response.getBody().getMessage());
    }

    @Test
    void handleAuthorizationDenied_shouldReturn403() {

        AuthorizationDeniedException exception =
                new AuthorizationDeniedException("Authorization denied");

        ResponseEntity<ErrorResponse> response =
                handler.handleAuthorizationDenied(exception);

        assertEquals(403, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().getStatus());
        assertEquals("Access denied", response.getBody().getMessage());
    }

    @Test
    void handleIllegalArgumentException_shouldReturn400() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid argument");

        ResponseEntity<ErrorResponse> response =
                handler.handleIllegalArgumentException(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Invalid argument", response.getBody().getMessage());
    }

    @Test
    void handleInvalidDateRange_shouldReturn400() {

        InvalidDateRangeException exception =
                new InvalidDateRangeException("End date must be after start date");

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidDateRange(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals(
                "End date must be after start date",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleInvalidValueRange_shouldReturn400() {

        InvalidValueRangeException exception =
                new InvalidValueRangeException("Value must be positive");

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidValueRange(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Value must be positive", response.getBody().getMessage());
    }

    @Test
    void handleApprovalStateConflict_shouldReturn409() {

        ApprovalStateConflictException exception =
                new ApprovalStateConflictException(
                        "Approval has already been processed"
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleApprovalStateConflict(exception);

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals(
                "Approval has already been processed",
                response.getBody().getMessage()
        );
    }
}
