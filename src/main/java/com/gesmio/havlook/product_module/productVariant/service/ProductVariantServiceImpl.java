package com.gesmio.havlook.product_module.productVariant.service;

import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantStatus;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantCreateRequest;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantResponse;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantUpdateRequest;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.mapper.ProductVariantMapper;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.entity.ProductStatus;
import com.gesmio.havlook.product_module.product_base.exceptions.ProductNotFoundException;
import com.gesmio.havlook.product_module.product_base.service.ProductOwnershipValidator;
import com.gesmio.havlook.product_module.productVariant.exceptions.ProductVariantAlreadyExistsException;
import com.gesmio.havlook.product_module.productVariant.exceptions.ProductVariantNotFoundException;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductVariantServiceImpl implements ProductVariantService {

    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;
    private final ProductVariantMapper productVariantMapper;
    private final ProductOwnershipValidator ownershipValidator;

    @Override
    public ProductVariantResponse createVariant(
            ProductVariantCreateRequest request) {

        ProductEntity productEntity = productRepository.findById(
                request.getProductId()
        ).orElseThrow(() ->
                new ProductNotFoundException(
                        "Product not found with id: "
                                + request.getProductId()
                )
        );

        ownershipValidator.validateProductOwnership(productEntity);
        if (productEntity.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("Cannot add variant to an inactive product");
        }

        String sku = request.getSku().trim();

        if (productVariantRepository.existsBySkuIgnoreCase(sku)) {
            throw new ProductVariantAlreadyExistsException(
                    "Variant with SKU already exists: " + sku
            );
        }

        ProductVariantEntity variant =
                productVariantMapper.toEntity(request);

        variant.setProductEntity(productEntity);

        ProductVariantEntity savedVariant =
                productVariantRepository.save(variant);

        return productVariantMapper.toResponse(savedVariant);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariantResponse getVariantById(Long id) {

        ProductVariantEntity variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with id: "
                                                + id
                                )
                        );

        return productVariantMapper.toResponse(variant);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariantResponse getVariantBySku(
            String sku) {

        ProductVariantEntity variant =
                productVariantRepository
                        .findBySkuIgnoreCase(sku.trim())
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with SKU: "
                                                + sku
                                )
                        );

        return productVariantMapper.toResponse(variant);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductVariantResponse> getVariantsByProduct(
            Long productId,
            Pageable pageable) {

        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + productId));
        ownershipValidator.validateProductOwnership(product);

        return productVariantRepository
                .findByProductEntity_Id(
                        productId,
                        pageable
                )
                .map(productVariantMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductVariantResponse> getActiveVariantsByProduct(
            Long productId,
            Pageable pageable) {

        validateProductExists(productId);

        return productVariantRepository
                .findByProductEntity_IdAndStatus(
                        productId,
                        ProductVariantStatus.ACTIVE,
                        pageable
                )
                .map(productVariantMapper::toResponse);
    }

    @Override
    public ProductVariantResponse updateVariant(
            Long id,
            ProductVariantUpdateRequest request) {

        ProductVariantEntity variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateVariantOwnership(variant);

        String sku = request.getSku().trim();

        if (productVariantRepository
                .existsBySkuIgnoreCaseAndIdNot(sku, id)) {

            throw new ProductVariantAlreadyExistsException(
                    "Variant with SKU already exists: " + sku
            );
        }

        productVariantMapper.updateEntity(
                request,
                variant
        );

        ProductVariantEntity updatedVariant =
                productVariantRepository.save(variant);

        return productVariantMapper.toResponse(updatedVariant);
    }

    @Override
    public void deactivateVariant(Long id) {

        ProductVariantEntity variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateVariantOwnership(variant);

        variant.setStatus(ProductVariantStatus.INACTIVE);

        productVariantRepository.save(variant);
    }

    @Override
    public ProductVariantResponse restoreVariant(Long id) {

        ProductVariantEntity variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateVariantOwnership(variant);
        if (variant.getProductEntity().getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("Cannot restore variant of an inactive product");
        }

        variant.setStatus(ProductVariantStatus.ACTIVE);

        ProductVariantEntity restoredVariant =
                productVariantRepository.save(variant);

        return productVariantMapper.toResponse(restoredVariant);
    }

    private void validateProductExists(Long productId) {

        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(
                    "Product not found with id: " + productId
            );
        }
    }
}