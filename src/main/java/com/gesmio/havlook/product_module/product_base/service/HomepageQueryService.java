
package com.gesmio.havlook.product_module.product_base.service;

import com.gesmio.havlook.product_module.product_base.repository.HomepageProductProjection;
import com.gesmio.havlook.product_module.product_base.repository.HomepageProductRepository;

import com.gesmio.havlook.product_module.productVariant.repository.HomepageVariantProjection;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;

import com.gesmio.havlook.product_module.productImage.repository.HomepageImageProjection;
import com.gesmio.havlook.product_module.productImage.repository.ProductImageRepository;

import com.gesmio.havlook.product_module.productPrice.repository.HomepagePriceProjection;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class HomepageQueryService {

    private final HomepageProductRepository homepageProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductVariantPriceRepository productVariantPriceRepository;

    @Transactional(readOnly = true)
    public List<HomepageProductProjection> getMobiles() {

        long start = System.nanoTime();

        List<HomepageProductProjection> result =
                homepageProductRepository.findHomepageMobiles(
                        PageRequest.of(0, 8)
                );

        logTime("Mobiles Repository Call", start);

        return result;
    }

    @Transactional(readOnly = true)
    public List<HomepageProductProjection> getLaptops() {

        long start = System.nanoTime();

        List<HomepageProductProjection> result =
                homepageProductRepository.findHomepageLaptops(
                        PageRequest.of(0, 8)
                );

        logTime("Laptops Repository Call", start);

        return result;
    }

    @Transactional(readOnly = true)
    public List<HomepageProductProjection> getFashion() {

        long start = System.nanoTime();

        List<HomepageProductProjection> result =
                homepageProductRepository.findHomepageFashion(
                        PageRequest.of(0, 8)
                );

        logTime("Fashion Repository Call", start);

        return result;
    }

    @Transactional(readOnly = true)
    public List<HomepageVariantProjection> getVariants(
            List<Long> productIds
    ) {

        long start = System.nanoTime();

        if (productIds == null || productIds.isEmpty()) {
            logTime("Variants Repository Call - Empty", start);
            return List.of();
        }

        List<HomepageVariantProjection> result =
                productVariantRepository.findHomepageVariants(productIds);

        logTime("Variants Repository Call", start);

        return result;
    }

    @Transactional(readOnly = true)
    public List<HomepageImageProjection> getImages(
            List<Long> productIds
    ) {

        long start = System.nanoTime();

        if (productIds == null || productIds.isEmpty()) {
            logTime("Images Repository Call - Empty", start);
            return List.of();
        }

        List<HomepageImageProjection> result =
                productImageRepository.findHomepageImages(productIds);

        logTime("Images Repository Call", start);

        return result;
    }

    @Transactional(readOnly = true)
    public List<HomepagePriceProjection> getPrices(
            List<Long> variantIds
    ) {

        long start = System.nanoTime();

        if (variantIds == null || variantIds.isEmpty()) {
            logTime("Prices Repository Call - Empty", start);
            return List.of();
        }

        List<HomepagePriceProjection> result =
                productVariantPriceRepository.findHomepagePrices(variantIds);

        logTime("Prices Repository Call", start);

        return result;
    }

    private void logTime(String operation, long start) {

        double elapsedMs =
                (System.nanoTime() - start) / 1_000_000.0;

        log.info(
                "[HOMEPAGE DB PERFORMANCE] {} : {} ms",
                operation,
                String.format("%.2f", elapsedMs)
        );
    }
}
