
package com.gesmio.havlook.product_module.product_base.service;

import com.gesmio.havlook.product_module.product_base.dto.HomepageProductCardResponse;
import com.gesmio.havlook.product_module.product_base.dto.HomepageResponse;
import com.gesmio.havlook.product_module.product_base.repository.HomepageProductProjection;

import com.gesmio.havlook.product_module.productVariant.repository.HomepageVariantProjection;
import com.gesmio.havlook.product_module.productImage.repository.HomepageImageProjection;
import com.gesmio.havlook.product_module.productPrice.repository.HomepagePriceProjection;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HomepageServiceImpl implements HomepageService {

    private final HomepageQueryService homepageQueryService;
    private final Executor homepageExecutor;

    public HomepageServiceImpl(
            HomepageQueryService homepageQueryService,
            @Qualifier("homepageExecutor") Executor homepageExecutor) {

        this.homepageQueryService = homepageQueryService;
        this.homepageExecutor = homepageExecutor;
    }

    @Override
    public HomepageResponse getHomepageData() {

        // 1. FETCH PRODUCTS IN PARALLEL

        CompletableFuture<List<HomepageProductProjection>> mobilesFuture =
                CompletableFuture.supplyAsync(
                        homepageQueryService::getMobiles,
                        homepageExecutor
                );

        CompletableFuture<List<HomepageProductProjection>> laptopsFuture =
                CompletableFuture.supplyAsync(
                        homepageQueryService::getLaptops,
                        homepageExecutor
                );

        CompletableFuture<List<HomepageProductProjection>> fashionFuture =
                CompletableFuture.supplyAsync(
                        homepageQueryService::getFashion,
                        homepageExecutor
                );

        CompletableFuture.allOf(
                mobilesFuture,
                laptopsFuture,
                fashionFuture
        ).join();

        List<HomepageProductProjection> mobiles = mobilesFuture.join();
        List<HomepageProductProjection> laptops = laptopsFuture.join();
        List<HomepageProductProjection> fashion = fashionFuture.join();

        // 2. COLLECT UNIQUE PRODUCT IDS

        Set<Long> uniqueProductIds = new LinkedHashSet<>();

        mobiles.forEach(product ->
                uniqueProductIds.add(product.getId())
        );

        laptops.forEach(product ->
                uniqueProductIds.add(product.getId())
        );

        fashion.forEach(product ->
                uniqueProductIds.add(product.getId())
        );

        List<Long> productIds = new ArrayList<>(uniqueProductIds);

        // 3. HANDLE EMPTY PRODUCT RESULT

        if (productIds.isEmpty()) {

            return HomepageResponse.builder()
                    .hero(null)
                    .mobiles(Collections.emptyList())
                    .laptops(Collections.emptyList())
                    .fashion(Collections.emptyList())
                    .build();
        }

        // 4. FETCH VARIANTS AND IMAGES IN PARALLEL

        CompletableFuture<List<HomepageVariantProjection>> variantsFuture =
                CompletableFuture.supplyAsync(
                        () -> homepageQueryService.getVariants(productIds),
                        homepageExecutor
                );

        CompletableFuture<List<HomepageImageProjection>> imagesFuture =
                CompletableFuture.supplyAsync(
                        () -> homepageQueryService.getImages(productIds),
                        homepageExecutor
                );

        CompletableFuture.allOf(
                variantsFuture,
                imagesFuture
        ).join();

        List<HomepageVariantProjection> variants = variantsFuture.join();
        List<HomepageImageProjection> images = imagesFuture.join();

        // 5. SELECT FIRST VARIANT FOR EACH PRODUCT

        Map<Long, HomepageVariantProjection> firstVariantByProduct =
                new LinkedHashMap<>();

        for (HomepageVariantProjection variant : variants) {

            firstVariantByProduct.putIfAbsent(
                    variant.getProductId(),
                    variant
            );
        }

        List<Long> variantIds = firstVariantByProduct.values()
                .stream()
                .map(HomepageVariantProjection::getId)
                .toList();

        // 6. FETCH PRICES

        List<HomepagePriceProjection> prices =
                homepageQueryService.getPrices(variantIds);

        Map<Long, HomepagePriceProjection> priceByVariant =
                prices.stream()
                        .collect(Collectors.toMap(
                                HomepagePriceProjection::getVariantId,
                                Function.identity(),
                                (existing, replacement) -> existing
                        ));

        // 7. SELECT PRIMARY IMAGE

        Map<Long, HomepageImageProjection> imageByProduct =
                new HashMap<>();

        for (HomepageImageProjection image : images) {

            Long productId = image.getProductId();

            HomepageImageProjection existing =
                    imageByProduct.get(productId);

            if (existing == null ||
                    (!Boolean.TRUE.equals(existing.getIsPrimary())
                            && Boolean.TRUE.equals(image.getIsPrimary()))) {

                imageByProduct.put(productId, image);
            }
        }

        // 8. BUILD MOBILE CARDS

        List<HomepageProductCardResponse> mobileCards =
                buildCards(
                        mobiles,
                        firstVariantByProduct,
                        priceByVariant,
                        imageByProduct
                );

        // 9. BUILD LAPTOP CARDS

        List<HomepageProductCardResponse> laptopCards =
                buildCards(
                        laptops,
                        firstVariantByProduct,
                        priceByVariant,
                        imageByProduct
                );

        // 10. BUILD FASHION CARDS

        List<HomepageProductCardResponse> fashionCards =
                buildCards(
                        fashion,
                        firstVariantByProduct,
                        priceByVariant,
                        imageByProduct
                );

        // 11. BUILD HERO AND HOMEPAGE RESPONSE

        HomepageProductCardResponse hero =
                mobileCards.isEmpty()
                        ? null
                        : mobileCards.get(0);

        return HomepageResponse.builder()
                .hero(hero)
                .mobiles(mobileCards)
                .laptops(laptopCards)
                .fashion(fashionCards)
                .build();
    }

    // BUILD HOMEPAGE PRODUCT CARDS

    private List<HomepageProductCardResponse> buildCards(

            List<HomepageProductProjection> products,

            Map<Long, HomepageVariantProjection> variants,

            Map<Long, HomepagePriceProjection> prices,

            Map<Long, HomepageImageProjection> images
    ) {

        List<HomepageProductCardResponse> cards =
                new ArrayList<>();

        for (HomepageProductProjection product : products) {

            Long productId = product.getId();

            HomepageVariantProjection variant =
                    variants.get(productId);

            HomepagePriceProjection price =
                    variant == null
                            ? null
                            : prices.get(variant.getId());

            HomepageImageProjection image =
                    images.get(productId);

            cards.add(
                    HomepageProductCardResponse.builder()
                            .id(productId)
                            .name(product.getName())
                            .slug(product.getSlug())
                            .sellingPrice(
                                    price == null
                                            ? null
                                            : price.getSellingPrice()
                            )
                            .mrp(
                                    price == null
                                            ? null
                                            : price.getMrp()
                            )
                            .currency(
                                    price == null
                                            ? null
                                            : price.getCurrency()
                            )
                            .imageUrl(
                                    image == null
                                            ? null
                                            : image.getImageUrl()
                            )
                            .build()
            );
        }

        return cards;
    }
}
