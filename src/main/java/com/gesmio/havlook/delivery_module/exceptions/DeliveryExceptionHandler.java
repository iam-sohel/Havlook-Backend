package com.gesmio.havlook.delivery_module.exceptions;

import com.gesmio.havlook.common.dto.CommonResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(0)
@RestControllerAdvice(basePackages = "com.gesmio.havlook.delivery_module")
public class DeliveryExceptionHandler {

    @ExceptionHandler(DeliveryRuleNotFoundException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleNotFound(DeliveryRuleNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "DELIVERY_RULE_NOT_FOUND"));
    }

    @ExceptionHandler(DeliveryRuleConfigurationException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleConfiguration(DeliveryRuleConfigurationException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new CommonResponseDto<>(false, "Delivery configuration unavailable", null, "DELIVERY_CONFIGURATION_ERROR"));
    }

    @ExceptionHandler(DeliveryException.class)
    public ResponseEntity<CommonResponseDto<Void>> handleDelivery(DeliveryException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, ex.getMessage(), null, "DELIVERY_VALIDATION_ERROR"));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<CommonResponseDto<Void>> handleBadParam(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new CommonResponseDto<>(false, "Invalid delivery calculation parameter", null, "DELIVERY_INVALID_PARAMETER"));
    }
}
