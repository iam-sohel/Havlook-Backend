package com.gesmio.havlook.seller_module.inventory_module.exceptions;

import com.gesmio.havlook.common.dto.CommonResponseDto;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Handles exceptions thrown by seller inventory endpoints so errors return
 * structured JSON responses instead of falling through to Spring Security /error.
 */
@Order(0)
@RestControllerAdvice(
        basePackages = "com.gesmio.havlook.seller_module.inventory_module.controller"
)
public class InventoryExceptionHandler {

    @ExceptionHandler({
            InventoryNotFoundException.class,
            InventoryItemNotFoundException.class,
            InventoryProductVariantNotFoundException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleNotFound(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "INVENTORY_NOT_FOUND"));
    }

    @ExceptionHandler({
            InventoryWarehouseException.class,
            InventoryWarehouseInactiveException.class,
            InventoryValidationException.class,
            InventoryStockException.class,
            InsufficientStockException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleBadRequest(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "INVENTORY_VALIDATION_ERROR"));
    }

    @ExceptionHandler({
            InventoryAlreadyExistsException.class,
            InventoryProductVariantAlreadyExistsException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleConflict(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "INVENTORY_CONFLICT"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        if (message.isBlank()) {
            message = "Validation failed";
        }
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, message, null, "VALIDATION_ERROR"));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleConstraintViolation(
            ConstraintViolationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "VALIDATION_ERROR"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleInvalidRequestBody(
            HttpMessageNotReadableException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, "Invalid request body", null, "INVALID_REQUEST_BODY"));
    }
}
