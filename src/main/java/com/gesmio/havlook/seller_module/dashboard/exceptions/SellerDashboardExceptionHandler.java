package com.gesmio.havlook.seller_module.dashboard.exceptions;

import com.gesmio.havlook.common.dto.CommonResponseDto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(
        basePackages =
                "com.gesmio.havlook.seller_module.dashboard.controller"
)
public class SellerDashboardExceptionHandler {

    // =========================================================
    // SELLER NOT FOUND
    // =========================================================

    @ExceptionHandler(SellerNotFoundException.class)
    public ResponseEntity<CommonResponseDto<Void>>
    handleSellerNotFound(
            SellerNotFoundException ex) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(
                        new CommonResponseDto<>(
                                false,
                                ex.getMessage(),
                                null,
                                "SELLER_NOT_FOUND"
                        )
                );
    }

    // =========================================================
    // SELLER INACTIVE
    // =========================================================

    @ExceptionHandler(SellerInactiveException.class)
    public ResponseEntity<CommonResponseDto<Void>>
    handleSellerInactive(
            SellerInactiveException ex) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(
                        new CommonResponseDto<>(
                                false,
                                ex.getMessage(),
                                null,
                                "SELLER_INACTIVE"
                        )
                );
    }
}