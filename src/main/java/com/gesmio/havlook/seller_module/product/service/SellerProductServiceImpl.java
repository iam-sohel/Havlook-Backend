package com.gesmio.havlook.seller_module.product.service;

import com.gesmio.havlook.brand_module.entity.Brand;
import com.gesmio.havlook.brand_module.entity.BrandStatus;
import com.gesmio.havlook.brand_module.repository.BrandRepository;
import com.gesmio.havlook.category_module.entity.Category;
import com.gesmio.havlook.category_module.entity.CategoryStatus;
import com.gesmio.havlook.category_module.repository.CategoryRepository;
import com.gesmio.havlook.product_module.productImage.entity.ProductImageEntity;
import com.gesmio.havlook.product_module.productImage.repository.ProductImageRepository;
import com.gesmio.havlook.product_module.productInformation.entity.ProductInformationEntity;
import com.gesmio.havlook.product_module.productInformation.repository.ProductInformationRepository;
import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;
import com.gesmio.havlook.product_module.productSpecification.entity.ProductSpecification;
import com.gesmio.havlook.product_module.productSpecification.repository.ProductSpecificationRepository;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantStatus;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.entity.ProductStatus;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import com.gesmio.havlook.product_module.variantAttribute.entity.VariantAttributeEntity;
import com.gesmio.havlook.product_module.variantAttribute.repository.VariantAttributeRepository;
import com.gesmio.havlook.seller_module.inventory_module.entity.Inventory;
import com.gesmio.havlook.seller_module.inventory_module.entity.InventoryItem;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryItemRepository;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryRepository;
import com.gesmio.havlook.seller_module.product.dto.*;
import com.gesmio.havlook.seller_module.product.exceptions.SellerNotFoundException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductAlreadyExistsException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductImageException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductInventoryException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductPriceException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductValidationException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductVariantAlreadyExistsException;
import com.gesmio.havlook.seller_module.product.exceptions.SellerProductWarehouseException;
import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import com.gesmio.havlook.seller_module.warehouse_module.entity.Warehouse;
import com.gesmio.havlook.seller_module.warehouse_module.entity.WarehouseStatus;
import com.gesmio.havlook.seller_module.warehouse_module.repository.WarehouseRepository;
import com.gesmio.havlook.subcategory_module.entity.SubCategory;
import com.gesmio.havlook.subcategory_module.entity.SubCategoryStatus;
import com.gesmio.havlook.subcategory_module.repository.SubCategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.io.IOException;
import java.net.URI;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SellerProductServiceImpl implements SellerProductService {

    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final BrandRepository brandRepository;
    private final ProductInformationRepository productInformationRepository;
    private final ProductSpecificationRepository productSpecificationRepository;
    private final ProductVariantRepository productVariantRepository;
    private final VariantAttributeRepository variantAttributeRepository;
    private final ProductVariantPriceRepository productVariantPriceRepository;
    private final ProductImageRepository productImageRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryItemRepository inventoryItemRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${supabase.url}")
    private String supabaseUrl;

    @Value("${supabase.service-role-key}")
    private String supabaseSecretKey;

    @Value("${supabase.storage-authorization-key}")
    private String supabaseStorageAuthorizationKey;

    @Value("${supabase.product-bucket:product-images}")
    private String productBucket;

    @Override
    public SellerProductResponse createProduct(
            Long userId,
            SellerProductCreateRequest request,
            MultipartFile[] images
    ) {
        validateUserId(userId);

        if (request == null) {
            throw new SellerProductValidationException(
                    "Product data is required"
            );
        }

        Seller seller = getSellerByUserId(userId);

        Category category = categoryRepository
                .findByIdAndStatus(
                        request.getCategoryId(),
                        CategoryStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Active category not found"
                        )
                );

        SubCategory subCategory = subCategoryRepository
                .findByIdAndStatus(
                        request.getSubCategoryId(),
                        SubCategoryStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Active subcategory not found"
                        )
                );

        if (subCategory.getCategory() == null ||
                !subCategory.getCategory()
                        .getId()
                        .equals(category.getId())) {
            throw new SellerProductValidationException(
                    "Subcategory does not belong to selected category"
            );
        }

        Brand brand = null;

        if (request.getBrandId() != null && request.getBrandId() > 0) {
            brand = brandRepository
                    .findByIdAndStatus(
                            request.getBrandId(),
                            BrandStatus.ACTIVE
                    )
                    .orElseThrow(() ->
                            new SellerProductValidationException(
                                    "Active brand not found"
                            )
                    );
        }

        String slug = normalizeRequired(
                request.getSlug(),
                "Product slug"
        );

        if (productRepository.existsBySlugIgnoreCase(slug)) {
            throw new SellerProductAlreadyExistsException(
                    "Product slug already exists: " + slug
            );
        }

        String productName = normalizeRequired(
                request.getName(),
                "Product name"
        );
        validateSpecifications(request.getSpecifications());
        validateVariants(request.getVariants());

        ProductEntity product = ProductEntity.builder()
                .seller(seller)
                .category(category)
                .subCategory(subCategory)
                .brand(brand)
                .name(productName)
                .slug(slug)
                .description(request.getDescription())
                .status(ProductStatus.ACTIVE)
                .build();

        product = productRepository.save(product);

        if (request.getInformation() != null) {
            ProductInformationEntity information =
                    ProductInformationEntity.builder()
                            .productEntity(product)
                            .shortDescription(
                                    request.getInformation()
                                            .getShortDescription()
                            )
                            .longDescription(
                                    request.getInformation()
                                            .getLongDescription()
                            )
                            .warranty(
                                    request.getInformation()
                                            .getWarranty()
                            )
                            .manufacturer(
                                    request.getInformation()
                                            .getManufacturer()
                            )
                            .build();

            productInformationRepository.save(information);
        }

        if (request.getSpecifications() != null &&
                !request.getSpecifications().isEmpty()) {

            for (SellerProductSpecificationRequest specificationRequest
                    : request.getSpecifications()) {

                ProductSpecification specification =
                        ProductSpecification.builder()
                                .productEntity(product)
                                .specificationName(
                                        normalizeRequired(
                                                specificationRequest
                                                        .getSpecificationName(),
                                                "Specification name"
                                        )
                                )
                                .specificationValue(
                                        normalizeRequired(
                                                specificationRequest
                                                        .getSpecificationValue(),
                                                "Specification value"
                                        )
                                )
                                .build();

                productSpecificationRepository.save(specification);
            }
        }

        if (request.getVariants() != null &&
                !request.getVariants().isEmpty()) {

            for (SellerProductVariantRequest variantRequest
                    : request.getVariants()) {
                createVariant(product, seller, variantRequest);
            }
        }

        // Save image URLs supplied in the product JSON.
        boolean primaryImageAssigned = false;

        if (request.getImages() != null &&
                !request.getImages().isEmpty()) {

            int displayOrder = 0;

            for (String imageUrl : request.getImages()) {

                if (imageUrl == null || imageUrl.isBlank()) {
                    continue;
                }

                String validatedUrl = validateImageUrl(imageUrl);

                ProductImageEntity imageEntity =
                        ProductImageEntity.builder()
                                .productEntity(product)
                                .imageUrl(validatedUrl)
                                .isPrimary(!primaryImageAssigned)
                                .displayOrder(displayOrder++)
                                .build();

                productImageRepository.save(imageEntity);
                primaryImageAssigned = true;
            }
        }

        // Keep existing multipart image upload support.
        if (images != null && images.length > 0) {
            uploadProductImages(
                    product,
                    seller,
                    images,
                    primaryImageAssigned
            );
        }

        return mapToResponse(product);
    }

    private ProductVariantEntity createVariant(
            ProductEntity product,
            Seller seller,
            SellerProductVariantRequest request
    ) {
        if (request == null) {
            throw new SellerProductValidationException(
                    "Product variant data is required"
            );
        }

        String sku = normalizeRequired(request.getSku(), "SKU");

        if (productVariantRepository.existsBySkuIgnoreCase(sku)) {
            throw new SellerProductVariantAlreadyExistsException(
                    "SKU already exists: " + sku
            );
        }

        validateVariantAttributes(request.getAttributes());

        if (request.getPrice() != null) {
            validatePrice(request.getPrice());
        }

        validateInventories(seller, request.getInventories());

        ProductVariantEntity variant =
                ProductVariantEntity.builder()
                        .productEntity(product)
                        .sku(sku)
                        .status(ProductVariantStatus.ACTIVE)
                        .build();

        variant = productVariantRepository.save(variant);

        for (SellerProductVariantAttributeRequest attributeRequest
                : request.getAttributes()) {

            if (attributeRequest == null) {
                throw new SellerProductValidationException(
                        "Variant attribute data is required"
                );
            }

            VariantAttributeEntity attribute =
                    VariantAttributeEntity.builder()
                            .variant(variant)
                            .attributeName(
                                    normalizeRequired(
                                            attributeRequest.getAttributeName(),
                                            "Attribute name"
                                    )
                            )
                            .attributeValue(
                                    normalizeRequired(
                                            attributeRequest.getAttributeValue(),
                                            "Attribute value"
                                    )
                            )
                            .build();

            variantAttributeRepository.save(attribute);
        }

        if (request.getPrice() != null) {
            SellerProductVariantPriceRequest priceRequest =
                    request.getPrice();

            BigDecimal discount = calculateDiscountPercentage(
                    priceRequest.getMrp(),
                    priceRequest.getSellingPrice()
            );

            String currency = normalizeRequired(
                    priceRequest.getCurrency(),
                    "Currency"
            ).toUpperCase(Locale.ROOT);

            ProductVariantPriceEntity price =
                    ProductVariantPriceEntity.builder()
                            .productVariant(variant)
                            .mrp(priceRequest.getMrp())
                            .sellingPrice(priceRequest.getSellingPrice())
                            .discountPercentage(discount)
                            .currency(currency)
                            .effectiveFrom(
                                    java.time.LocalDateTime.now()
                            )
                            .build();

            productVariantPriceRepository.save(price);
        }

        if (request.getInventories() != null &&
                !request.getInventories().isEmpty()) {

            for (SellerProductInventoryRequest inventoryRequest
                    : request.getInventories()) {

                if (inventoryRequest == null) {
                    throw new SellerProductInventoryException(
                            "Inventory data is required"
                    );
                }

                createInventoryItem(
                        seller,
                        variant,
                        inventoryRequest
                );
            }
        }

        return variant;
    }

    private InventoryItem createInventoryItem(
            Seller seller,
            ProductVariantEntity variant,
            SellerProductInventoryRequest request
    ) {
        if (request == null) {
            throw new SellerProductInventoryException(
                    "Inventory data is required"
            );
        }

        Warehouse warehouse = warehouseRepository
                .findByIdAndSeller(request.getWarehouseId(), seller)
                .orElseThrow(() ->
                        new SellerProductWarehouseException(
                                "Warehouse not found or does not belong to seller: "
                                        + request.getWarehouseId()
                        )
                );

        if (warehouse.getStatus() != WarehouseStatus.ACTIVE) {
            throw new SellerProductWarehouseException(
                    "Warehouse is not active: " + warehouse.getId()
            );
        }

        int quantity = request.getQuantity() == null
                ? 0 : request.getQuantity();

        int reserved = request.getReservedQuantity() == null
                ? 0 : request.getReservedQuantity();

        if (quantity < 0 || reserved < 0) {
            throw new SellerProductInventoryException(
                    "Inventory quantity cannot be negative"
            );
        }

        if (reserved > quantity) {
            throw new SellerProductInventoryException(
                    "Reserved quantity cannot be greater than quantity"
            );
        }

        int available = quantity - reserved;

        Inventory inventory = inventoryRepository
                .findByWarehouse(warehouse)
                .orElseGet(() ->
                        inventoryRepository.save(
                                Inventory.builder()
                                        .warehouse(warehouse)
                                        .build()
                        )
                );

        if (inventoryItemRepository
                .existsByInventoryIdAndProductVariantId(
                        inventory.getId(),
                        variant.getId()
                )) {
            throw new SellerProductInventoryException(
                    "Product variant already exists in warehouse: "
                            + warehouse.getId()
            );
        }

        InventoryItem item = InventoryItem.builder()
                .inventory(inventory)
                .productVariant(variant)
                .availableStock(available)
                .reservedStock(reserved)
                .build();

        return inventoryItemRepository.save(item);
    }

    private void uploadProductImages(
            ProductEntity product,
            Seller seller,
            MultipartFile[] images,
            boolean primaryAlreadyAssigned
    ) {
        boolean primaryAssigned = primaryAlreadyAssigned;

        int displayOrder = productImageRepository
                .findByProductEntity_IdOrderByDisplayOrderAsc(
                        product.getId()
                )
                .size();

        for (MultipartFile image : images) {
            validateImage(image);

            String objectPath = seller.getId()
                    + "/products/"
                    + product.getId()
                    + "/"
                    + UUID.randomUUID()
                    + getExtension(image);

            String imageUrl = uploadToSupabase(image, objectPath);

            ProductImageEntity imageEntity =
                    ProductImageEntity.builder()
                            .productEntity(product)
                            .imageUrl(imageUrl)
                            .isPrimary(!primaryAssigned)
                            .displayOrder(displayOrder++)
                            .build();

            productImageRepository.save(imageEntity);
            primaryAssigned = true;
        }
    }

    private String validateImageUrl(String imageUrl) {
        String trimmedUrl = imageUrl.trim();

        try {
            URI uri = URI.create(trimmedUrl);
            String scheme = uri.getScheme();

            if (scheme == null
                    || !("https".equalsIgnoreCase(scheme)
                    || "http".equalsIgnoreCase(scheme))
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {
                throw new SellerProductImageException(
                        "Invalid product image URL: " + trimmedUrl
                );
            }

            return uri.toASCIIString();

        } catch (IllegalArgumentException ex) {
            throw new SellerProductImageException(
                    "Invalid product image URL: " + trimmedUrl
            );
        }
    }

    private String uploadToSupabase(
            MultipartFile file,
            String objectPath
    ) {
        try {
            if (supabaseUrl == null || supabaseUrl.isBlank()) {
                throw new SellerProductImageException(
                        "Supabase URL is not configured"
                );
            }

            if (supabaseSecretKey == null || supabaseSecretKey.isBlank()) {
                throw new SellerProductImageException(
                        "Supabase secret key is not configured"
                );
            }

            if (supabaseStorageAuthorizationKey == null
                    || supabaseStorageAuthorizationKey.isBlank()) {
                throw new SellerProductImageException(
                        "Supabase storage authorization key is not configured"
                );
            }

            if (productBucket == null || productBucket.isBlank()) {
                throw new SellerProductImageException(
                        "Product image bucket is not configured"
                );
            }

            String cleanSupabaseUrl =
                    supabaseUrl.trim().replaceAll("/+$", "");
            String apiKey = supabaseSecretKey.trim();
            String authorizationKey =
                    supabaseStorageAuthorizationKey.trim();
            String cleanBucket = productBucket.trim();

            if (objectPath == null || objectPath.trim().isEmpty()) {
                throw new SellerProductImageException(
                        "Product image object path is required"
                );
            }

            String cleanObjectPath = objectPath.trim();

            if (!apiKey.startsWith("sb_secret_")) {
                throw new SellerProductImageException(
                        "Invalid Supabase secret key configuration"
                );
            }

            if (!authorizationKey.startsWith("eyJ")) {
                throw new SellerProductImageException(
                        "Invalid Supabase storage authorization key configuration"
                );
            }

            String uploadUrl = cleanSupabaseUrl
                    + "/storage/v1/object/"
                    + cleanBucket
                    + "/"
                    + cleanObjectPath;

            HttpHeaders headers = new HttpHeaders();

            String contentType = file.getContentType();

            if (contentType == null || contentType.trim().isEmpty()) {
                contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }

            headers.setContentType(MediaType.parseMediaType(contentType));
            headers.set("apikey", apiKey);
            headers.set(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + authorizationKey
            );
            headers.set("x-upsert", "false");

            HttpEntity<byte[]> requestEntity =
                    new HttpEntity<>(file.getBytes(), headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    uploadUrl,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.warn("Supabase product image upload failed with status {}", response.getStatusCode().value());
                throw new SellerProductImageException("Failed to upload product image to storage");
            }

            return cleanSupabaseUrl
                    + "/storage/v1/object/public/"
                    + cleanBucket
                    + "/"
                    + cleanObjectPath;

        } catch (HttpStatusCodeException e) {
            log.warn("Supabase product image upload HTTP error: {}", e.getStatusCode().value());
            throw new SellerProductImageException("Failed to upload product image to storage", e);
        } catch (IOException e) {
            throw new SellerProductImageException("Failed to read product image file", e);
        } catch (SellerProductImageException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Unexpected error uploading product image: {}", e.getClass().getSimpleName());
            throw new SellerProductImageException("Failed to upload product image", e);
        }
    }

    private void validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new SellerProductImageException(
                    "Product image cannot be empty"
            );
        }

        long maxSize = 5L * 1024L * 1024L;
        if (image.getSize() > maxSize) {
            throw new SellerProductImageException(
                    "Product image size must not exceed 5 MB"
            );
        }

        String contentType = image.getContentType();
        String normalizedType = contentType == null
                ? ""
                : contentType.toLowerCase(Locale.ROOT).trim();

        if (!normalizedType.equals("image/jpeg")
                && !normalizedType.equals("image/jpg")
                && !normalizedType.equals("image/png")
                && !normalizedType.equals("image/webp")) {
            throw new SellerProductImageException(
                    "Only JPEG, PNG, and WEBP image files are allowed"
            );
        }

        if (detectVerifiedImageExtension(image) == null) {
            throw new SellerProductImageException(
                    "Invalid image file signature. Only valid JPEG, PNG, or WEBP images are allowed"
            );
        }
    }

    private void validatePrice(SellerProductVariantPriceRequest price) {
        if (price == null) {
            throw new SellerProductPriceException(
                    "Price data is required"
            );
        }

        if (price.getMrp() == null || price.getSellingPrice() == null) {
            throw new SellerProductPriceException(
                    "MRP and selling price are required"
            );
        }

        if (price.getMrp().compareTo(price.getSellingPrice()) < 0) {
            throw new SellerProductPriceException(
                    "Selling price cannot be greater than MRP"
            );
        }

        if (price.getMrp().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SellerProductPriceException(
                    "MRP must be greater than zero"
            );
        }

        if (price.getSellingPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SellerProductPriceException(
                    "Selling price must be greater than zero"
            );
        }
    }

    private BigDecimal calculateDiscountPercentage(
            BigDecimal mrp,
            BigDecimal sellingPrice
    ) {
        if (mrp == null ||
                sellingPrice == null ||
                mrp.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        return mrp.subtract(sellingPrice)
                .divide(mrp, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void validateSpecifications(
            List<SellerProductSpecificationRequest> specifications
    ) {
        if (specifications == null || specifications.isEmpty()) {
            return;
        }

        Set<String> names = new HashSet<>();

        for (SellerProductSpecificationRequest specification
                : specifications) {
            if (specification == null) {
                throw new SellerProductValidationException(
                        "Specification data is required"
                );
            }

            String name = normalizeRequired(
                    specification.getSpecificationName(),
                    "Specification name"
            );

            if (!names.add(name.toLowerCase(Locale.ROOT))) {
                throw new SellerProductValidationException(
                        "Duplicate specification name: " + name
                );
            }
        }
    }

    private void validateVariants(
            List<SellerProductVariantRequest> variants
    ) {
        if (variants == null || variants.isEmpty()) {
            return;
        }

        Set<String> skus = new HashSet<>();

        for (SellerProductVariantRequest variant : variants) {
            if (variant == null) {
                throw new SellerProductValidationException(
                        "Product variant data is required"
                );
            }

            String sku = normalizeRequired(variant.getSku(), "SKU");

            if (!skus.add(sku.toLowerCase(Locale.ROOT))) {
                throw new SellerProductVariantAlreadyExistsException(
                        "Duplicate SKU in request: " + sku
                );
            }
        }
    }

    private void validateVariantAttributes(
            List<SellerProductVariantAttributeRequest> attributes
    ) {
        if (attributes == null || attributes.isEmpty()) {
            throw new SellerProductValidationException(
                    "At least one variant attribute is required"
            );
        }

        Set<String> names = new HashSet<>();

        for (SellerProductVariantAttributeRequest attribute : attributes) {
            if (attribute == null) {
                throw new SellerProductValidationException(
                        "Variant attribute data is required"
                );
            }

            String name = normalizeRequired(
                    attribute.getAttributeName(),
                    "Attribute name"
            );

            normalizeRequired(
                    attribute.getAttributeValue(),
                    "Attribute value"
            );

            if (!names.add(name.toLowerCase(Locale.ROOT))) {
                throw new SellerProductValidationException(
                        "Duplicate variant attribute: " + name
                );
            }
        }
    }

    private void validateInventories(
            Seller seller,
            List<SellerProductInventoryRequest> inventories
    ) {
        if (inventories == null || inventories.isEmpty()) {
            return;
        }

        Set<Long> warehouseIds = new HashSet<>();

        for (SellerProductInventoryRequest inventory : inventories) {
            if (inventory == null) {
                throw new SellerProductInventoryException(
                        "Inventory data is required"
                );
            }

            if (inventory.getWarehouseId() == null ||
                    inventory.getWarehouseId() <= 0) {
                throw new SellerProductWarehouseException(
                        "Warehouse ID must be greater than zero"
                );
            }

            if (!warehouseIds.add(inventory.getWarehouseId())) {
                throw new SellerProductWarehouseException(
                        "Duplicate warehouse in variant inventory: "
                                + inventory.getWarehouseId()
                );
            }

            Warehouse warehouse = warehouseRepository
                    .findByIdAndSeller(
                            inventory.getWarehouseId(),
                            seller
                    )
                    .orElseThrow(() ->
                            new SellerProductWarehouseException(
                                    "Warehouse not found or does not belong to seller: "
                                            + inventory.getWarehouseId()
                            )
                    );

            if (warehouse.getStatus() != WarehouseStatus.ACTIVE) {
                throw new SellerProductWarehouseException(
                        "Warehouse is not active: " + warehouse.getId()
                );
            }

            int quantity = inventory.getQuantity() == null
                    ? 0 : inventory.getQuantity();

            int reserved = inventory.getReservedQuantity() == null
                    ? 0 : inventory.getReservedQuantity();

            if (quantity < 0 || reserved < 0) {
                throw new SellerProductInventoryException(
                        "Inventory quantity cannot be negative"
                );
            }

            if (reserved > quantity) {
                throw new SellerProductInventoryException(
                        "Reserved quantity cannot be greater than quantity"
                );
            }
        }
    }

    @Transactional(readOnly = true)
    protected SellerProductResponse mapToResponse(ProductEntity product) {
        ProductInformationEntity information =
                productInformationRepository
                        .findByProductEntity_Id(product.getId())
                        .orElse(null);

        List<ProductSpecification> specifications =
                productSpecificationRepository
                        .findByProductEntity_IdOrderBySpecificationNameAsc(
                                product.getId()
                        );

        List<ProductVariantEntity> variants =
                productVariantRepository
                        .findByProductEntity_Id(product.getId());

        List<ProductImageEntity> images =
                productImageRepository
                        .findByProductEntity_IdOrderByDisplayOrderAsc(
                                product.getId()
                        );

        return SellerProductResponse.builder()
                .id(product.getId())
                .categoryId(product.getCategory().getId())
                .subCategoryId(product.getSubCategory().getId())
                .brandId(
                        product.getBrand() != null
                                ? product.getBrand().getId()
                                : null
                )
                .name(product.getName())
                .slug(product.getSlug())
                .description(product.getDescription())
                .status(product.getStatus().name())
                .information(mapInformation(information))
                .specifications(
                        specifications.stream()
                                .map(this::mapSpecification)
                                .toList()
                )
                .variants(
                        variants.stream()
                                .map(this::mapVariant)
                                .toList()
                )
                .images(
                        images.stream()
                                .map(this::mapImage)
                                .toList()
                )
                .build();
    }

    private SellerProductInformationResponse mapInformation(
            ProductInformationEntity information
    ) {
        if (information == null) {
            return null;
        }

        return SellerProductInformationResponse.builder()
                .shortDescription(information.getShortDescription())
                .longDescription(information.getLongDescription())
                .warranty(information.getWarranty())
                .manufacturer(information.getManufacturer())
                .build();
    }

    private SellerProductSpecificationResponse mapSpecification(
            ProductSpecification specification
    ) {
        return SellerProductSpecificationResponse.builder()
                .id(specification.getId())
                .specificationName(specification.getSpecificationName())
                .specificationValue(specification.getSpecificationValue())
                .build();
    }

    private SellerProductVariantResponse mapVariant(
            ProductVariantEntity variant
    ) {
        List<VariantAttributeEntity> attributes =
                variantAttributeRepository
                        .findByVariantIdOrderByAttributeNameAsc(
                                variant.getId()
                        );

        ProductVariantPriceEntity price =
                productVariantPriceRepository
                        .findByProductVariantId(variant.getId())
                        .orElse(null);

        List<InventoryItem> inventoryItems =
                inventoryItemRepository
                        .findByProductVariantId(variant.getId());

        return SellerProductVariantResponse.builder()
                .id(variant.getId())
                .sku(variant.getSku())
                .status(variant.getStatus().name())
                .attributes(
                        attributes.stream()
                                .map(this::mapAttribute)
                                .toList()
                )
                .price(mapPrice(price))
                .inventories(
                        inventoryItems.stream()
                                .map(this::mapInventory)
                                .toList()
                )
                .build();
    }

    private SellerProductVariantAttributeResponse mapAttribute(
            VariantAttributeEntity attribute
    ) {
        return SellerProductVariantAttributeResponse.builder()
                .id(attribute.getId())
                .attributeName(attribute.getAttributeName())
                .attributeValue(attribute.getAttributeValue())
                .build();
    }

    private SellerProductVariantPriceResponse mapPrice(
            ProductVariantPriceEntity price
    ) {
        if (price == null) {
            return null;
        }

        return SellerProductVariantPriceResponse.builder()
                .id(price.getId())
                .mrp(price.getMrp())
                .sellingPrice(price.getSellingPrice())
                .discountPercentage(price.getDiscountPercentage())
                .currency(price.getCurrency())
                .build();
    }

    private SellerProductInventoryResponse mapInventory(
            InventoryItem item
    ) {
        int available = safeStock(item.getAvailableStock());
        int reserved = safeStock(item.getReservedStock());
        int quantity = available + reserved;

        return SellerProductInventoryResponse.builder()
                .id(item.getId())
                .warehouseId(
                        item.getInventory().getWarehouse().getId()
                )
                .quantity(quantity)
                .reservedQuantity(reserved)
                .availableQuantity(available)
                .stockStatus(available > 0 ? "IN_STOCK" : "OUT_OF_STOCK")
                .build();
    }

    private SellerProductImageResponse mapImage(ProductImageEntity image) {
        return SellerProductImageResponse.builder()
                .id(image.getId())
                .imageUrl(image.getImageUrl())
                .isPrimary(image.getIsPrimary())
                .displayOrder(image.getDisplayOrder())
                .build();
    }

    private Seller getSellerByUserId(Long userId) {
        return sellerRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new SellerNotFoundException(
                                "Seller profile not found"
                        )
                );
    }

    private void validateUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new SellerProductValidationException(
                    "User ID must be greater than zero"
            );
        }
    }

    private String normalizeRequired(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new SellerProductValidationException(
                    fieldName + " is required"
            );
        }

        return value.trim();
    }

    private int safeStock(Integer stock) {
        return stock == null ? 0 : stock;
    }

    private String getExtension(MultipartFile file) {
        String verifiedExt = detectVerifiedImageExtension(file);
        if (verifiedExt != null) {
            return verifiedExt;
        }
        throw new SellerProductImageException("Unsupported or invalid image format");
    }

    private String detectVerifiedImageExtension(MultipartFile file) {
        if (file == null) {
            return null;
        }
        try (java.io.InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(12);
            if (header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF) {
                return ".jpg";
            }
            if (header.length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 'P'
                    && header[2] == 'N'
                    && header[3] == 'G'
                    && (header[4] & 0xFF) == 0x0D
                    && (header[5] & 0xFF) == 0x0A
                    && (header[6] & 0xFF) == 0x1A
                    && (header[7] & 0xFF) == 0x0A) {
                return ".png";
            }
            if (header.length >= 12
                    && header[0] == 'R'
                    && header[1] == 'I'
                    && header[2] == 'F'
                    && header[3] == 'F'
                    && header[8] == 'W'
                    && header[9] == 'E'
                    && header[10] == 'B'
                    && header[11] == 'P') {
                return ".webp";
            }
            return null;
        } catch (IOException ex) {
            return null;
        }
    }


    // =========================================================
    // SELLER PRODUCT LIST
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<SellerProductResponse> getSellerProducts(
            Long userId,
            Pageable pageable
    ) {
        validateUserId(userId);

        if (pageable == null) {
            throw new SellerProductValidationException(
                    "Pagination details are required"
            );
        }

        Seller seller = getSellerByUserId(userId);

        return productRepository
                .findAllBySellerId(seller.getId(), pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // SELLER PRODUCT SEARCH
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<SellerProductResponse> searchSellerProducts(
            Long userId,
            String keyword,
            Pageable pageable
    ) {
        validateUserId(userId);

        if (pageable == null) {
            throw new SellerProductValidationException(
                    "Pagination details are required"
            );
        }

        Seller seller = getSellerByUserId(userId);

        String searchKeyword = keyword == null
                ? null
                : keyword.trim();

        return productRepository
                .searchSellerProducts(
                        seller.getId(),
                        searchKeyword,
                        pageable
                )
                .map(this::mapToResponse);
    }

    // =========================================================
    // SELLER PRODUCT DETAILS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public SellerProductResponse getSellerProductById(
            Long userId,
            Long productId
    ) {
        validateUserId(userId);

        if (productId == null || productId <= 0) {
            throw new SellerProductValidationException(
                    "Invalid product ID"
            );
        }

        Seller seller = getSellerByUserId(userId);

        ProductEntity product = productRepository
                .findByIdAndSellerId(
                        productId,
                        seller.getId()
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Product not found"
                        )
                );

        return mapToResponse(product);
    }

    // =========================================================
    // UPDATE SELLER PRODUCT
    // =========================================================

    @Override
    public SellerProductResponse updateProduct(
            Long userId,
            Long productId,
            SellerProductCreateRequest request,
            MultipartFile[] images
    ) {
        validateUserId(userId);

        if (productId == null || productId <= 0) {
            throw new SellerProductValidationException(
                    "Invalid product ID"
            );
        }

        if (request == null) {
            throw new SellerProductValidationException(
                    "Product data is required"
            );
        }

        Seller seller = getSellerByUserId(userId);

        ProductEntity product = productRepository
                .findByIdAndSellerId(
                        productId,
                        seller.getId()
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Product not found"
                        )
                );

        Category category = categoryRepository
                .findByIdAndStatus(
                        request.getCategoryId(),
                        CategoryStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Active category not found"
                        )
                );

        SubCategory subCategory = subCategoryRepository
                .findByIdAndStatus(
                        request.getSubCategoryId(),
                        SubCategoryStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Active subcategory not found"
                        )
                );

        if (subCategory.getCategory() == null ||
                !subCategory.getCategory()
                        .getId()
                        .equals(category.getId())) {
            throw new SellerProductValidationException(
                    "Subcategory does not belong to selected category"
            );
        }

        Brand brand = null;

        if (request.getBrandId() != null &&
                request.getBrandId() > 0) {

            brand = brandRepository
                    .findByIdAndStatus(
                            request.getBrandId(),
                            BrandStatus.ACTIVE
                    )
                    .orElseThrow(() ->
                            new SellerProductValidationException(
                                    "Active brand not found"
                            )
                    );
        }

        String slug = normalizeRequired(
                request.getSlug(),
                "Product slug"
        );

        if (productRepository.existsBySlugIgnoreCaseAndIdNot(
                slug,
                productId
        )) {
            throw new SellerProductAlreadyExistsException(
                    "Product slug already exists: " + slug
            );
        }

        product.setCategory(category);
        product.setSubCategory(subCategory);
        product.setBrand(brand);
        product.setName(
                normalizeRequired(
                        request.getName(),
                        "Product name"
                )
        );
        product.setSlug(slug);
        product.setDescription(request.getDescription());

        productRepository.save(product);

        return mapToResponse(product);
    }

    // =========================================================
    // ACTIVATE / DEACTIVATE SELLER PRODUCT
    // =========================================================

    @Override
    public SellerProductResponse updateProductStatus(
            Long userId,
            Long productId,
            boolean active
    ) {
        validateUserId(userId);

        if (productId == null || productId <= 0) {
            throw new SellerProductValidationException(
                    "Invalid product ID"
            );
        }

        Seller seller = getSellerByUserId(userId);

        ProductEntity product = productRepository
                .findByIdAndSellerId(
                        productId,
                        seller.getId()
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Product not found"
                        )
                );

        product.setStatus(
                active
                        ? ProductStatus.ACTIVE
                        : ProductStatus.INACTIVE
        );

        productRepository.save(product);

        return mapToResponse(product);
    }

    // =========================================================
    // SAFE PRODUCT DEACTIVATION
    // =========================================================

    @Override
    public void deleteProduct(
            Long userId,
            Long productId
    ) {
        validateUserId(userId);

        if (productId == null || productId <= 0) {
            throw new SellerProductValidationException(
                    "Invalid product ID"
            );
        }

        Seller seller = getSellerByUserId(userId);

        ProductEntity product = productRepository
                .findByIdAndSellerId(
                        productId,
                        seller.getId()
                )
                .orElseThrow(() ->
                        new SellerProductValidationException(
                                "Product not found"
                        )
                );

        product.setStatus(ProductStatus.INACTIVE);

        productRepository.save(product);
    }

}