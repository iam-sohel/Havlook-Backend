
package com.gesmio.havlook.product_module.product_base.controller;

import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.product_module.product_base.dto.HomepageResponse;
import com.gesmio.havlook.product_module.product_base.service.HomepageService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/homepage")
@RequiredArgsConstructor
public class HomepageController {

    private final HomepageService homepageService;

    @GetMapping
    public ResponseEntity<CommonResponseDto<HomepageResponse>> getHomepage() {

        long start = System.nanoTime();

        HomepageResponse response =
                homepageService.getHomepageData();

        long end = System.nanoTime();

        System.out.println(
                "Homepage Service Time: "
                        + ((end - start) / 1_000_000.0)
                        + " ms"
        );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Homepage data fetched successfully",
                        response
                )
        );
    }
}
