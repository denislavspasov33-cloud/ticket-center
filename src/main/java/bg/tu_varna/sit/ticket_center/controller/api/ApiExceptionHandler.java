package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.response.ErrorDetail;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Превръща изключенията в JSON отговори с подходящ HTTP статус. */
@Log4j2
@Order(1)
@RestControllerAdvice(basePackageClasses = ApiExceptionHandler.class)
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDetail> notFound(ResourceNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorDetail> businessRule(BusinessRuleException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDetail> integrity(DataIntegrityViolationException e) {
        log.warn("Нарушено ограничение в базата: {}", e.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Данните са променени междувременно. Опитайте отново.");
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorDetail> validation(BindException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(ErrorDetail.of(HttpStatus.BAD_REQUEST, "Има невалидно попълнени полета.", fields));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorDetail> unreadable(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "Заявката не може да бъде прочетена.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDetail> accessDenied(AccessDeniedException e) {
        return error(HttpStatus.FORBIDDEN, "Нямате право на това действие.");
    }

    private ResponseEntity<ErrorDetail> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ErrorDetail.of(status, message));
    }
}
