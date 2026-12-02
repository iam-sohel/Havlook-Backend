package com.gesmio.havlook.common.exceptions;

import com.gesmio.havlook.brand_module.exceptions.BrandAlreadyExistsException;
import com.gesmio.havlook.brand_module.exceptions.BrandNotFoundException;
import com.gesmio.havlook.category_module.exceptions.CategoryAlreadyExistsException;
import com.gesmio.havlook.category_module.exceptions.CategoryInactiveException;
import com.gesmio.havlook.category_module.exceptions.CategoryNotFoundException;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.delivery_module.exceptions.DeliveryException;
import com.gesmio.havlook.delivery_module.exceptions.DeliveryRuleConfigurationException;
import com.gesmio.havlook.delivery_module.exceptions.DeliveryRuleNotFoundException;
import com.gesmio.havlook.order_module.exceptions.InvalidOrderStatusException;
import com.gesmio.havlook.order_module.exceptions.OrderCancellationException;
import com.gesmio.havlook.order_module.exceptions.OrderNotFoundException;
import com.gesmio.havlook.order_module.exceptions.OrderValidationException;
import com.gesmio.havlook.seller_module.auth.exceptions.SellerInactiveException;
import com.gesmio.havlook.seller_module.auth.exceptions.SellerNotFoundException;
import com.gesmio.havlook.seller_module.payment_module.exceptions.SellerDashboardValidationException;
import com.gesmio.havlook.seller_module.inventory_module.exceptions.InventoryItemNotFoundException;
import com.gesmio.havlook.seller_module.inventory_module.exceptions.InventoryNotFoundException;
import com.gesmio.havlook.seller_module.inventory_module.exceptions.InventoryStockException;
import com.gesmio.havlook.seller_module.inventory_module.exceptions.InventoryValidationException;
import com.gesmio.havlook.seller_module.payment_module.exceptions.InvalidEarningStatusException;
import com.gesmio.havlook.seller_module.payment_module.exceptions.SellerEarningNotFoundException;
import com.gesmio.havlook.subcategory_module.exceptions.SubCategoryAlreadyExistsException;
import com.gesmio.havlook.subcategory_module.exceptions.SubCategoryCategoryInactiveException;
import com.gesmio.havlook.subcategory_module.exceptions.SubCategoryNotFoundException;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistProductNotFoundException;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistUserNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Fallback exception handler running at lowest precedence so module-specific
 * handlers run first while guaranteeing cross-module exceptions never escape
 * to Tomcat /error HTML or 403 empty responses.
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<CommonResponseDto<Void>> handleNotFoundEndpoint(Exception ex) {
        return build(HttpStatus.NOT_FOUND, "Resource not found", "ENDPOINT_NOT_FOUND");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage() != null ? ex.getMessage() : "Access denied", "ACCESS_DENIED");
    }

    @ExceptionHandler({
            BrandNotFoundException.class,
            CategoryNotFoundException.class,
            SubCategoryNotFoundException.class,
            OrderNotFoundException.class,
            DeliveryRuleNotFoundException.class,
            InventoryNotFoundException.class,
            InventoryItemNotFoundException.class,
            WishlistProductNotFoundException.class,
            WishlistUserNotFoundException.class,
            SellerNotFoundException.class,
            com.gesmio.havlook.seller_module.payment_module.exceptions.SellerNotFoundException.class,
            SellerEarningNotFoundException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleCrossModuleNotFound(RuntimeException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), "RESOURCE_NOT_FOUND");
    }

    @ExceptionHandler({
            BrandAlreadyExistsException.class,
            CategoryAlreadyExistsException.class,
            SubCategoryAlreadyExistsException.class,
            InventoryStockException.class,
            InvalidEarningStatusException.class,
            DataIntegrityViolationException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleCrossModuleConflict(RuntimeException ex) {
        String message = ex instanceof DataIntegrityViolationException
                ? "Resource conflict or constraint violation"
                : ex.getMessage();
        return build(HttpStatus.CONFLICT, message, "RESOURCE_CONFLICT");
    }

    @ExceptionHandler(SellerInactiveException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleSellerInactive(SellerInactiveException ex) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), "SELLER_INACTIVE");
    }

    @ExceptionHandler({
            CategoryInactiveException.class,
            SubCategoryCategoryInactiveException.class,
            InvalidOrderStatusException.class,
            OrderCancellationException.class,
            OrderValidationException.class,
            DeliveryException.class,
            InventoryValidationException.class,
            SellerDashboardValidationException.class,
            IllegalArgumentException.class,
            IllegalStateException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleCrossModuleBadRequest(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), "VALIDATION_ERROR");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("Validation failed");
        return build(HttpStatus.BAD_REQUEST, msg, "VALIDATION_ERROR");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        return build(HttpStatus.BAD_REQUEST, "Constraint validation failed", "CONSTRAINT_VIOLATION");
    }

    @ExceptionHandler({
            MissingRequestHeaderException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            InvalidDataAccessApiUsageException.class
    })
    public ResponseEntity<CommonResponseDto<Void>> handleMalformedRequest(Exception ex) {
        return build(HttpStatus.BAD_REQUEST, "Malformed or invalid request", "BAD_REQUEST");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "HTTP method not supported", "METHOD_NOT_ALLOWED");
    }

    @ExceptionHandler(DeliveryRuleConfigurationException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleDeliveryConfig(DeliveryRuleConfigurationException ex) {
        log.error("Delivery rule configuration error: {}", ex.getMessage());
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Delivery configuration unavailable", "INTERNAL_SERVER_ERROR");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonResponseDto<Void>> handleGeneric(Exception ex) {
        log.error("Unhandled exception type={}", ex.getClass().getSimpleName(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected internal error occurred", "INTERNAL_SERVER_ERROR");
    }

    private ResponseEntity<CommonResponseDto<Void>> build(HttpStatus status, String message, String errorCode) {
        return ResponseEntity.status(status)
                .body(new CommonResponseDto<>(false, message, null, errorCode));
    }
}
