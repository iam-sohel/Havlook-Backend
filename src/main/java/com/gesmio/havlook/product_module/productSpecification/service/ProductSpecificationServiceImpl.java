package com.gesmio.havlook.product_module.productSpecification.service;

import com.gesmio.havlook.product_module.productSpecification.dto.ProductSpecificationCreateRequest;
import com.gesmio.havlook.product_module.productSpecification.dto.ProductSpecificationResponse;
import com.gesmio.havlook.product_module.productSpecification.dto.ProductSpecificationUpdateRequest;
import com.gesmio.havlook.product_module.productSpecification.entity.ProductSpecification;
import com.gesmio.havlook.product_module.productSpecification.mapper.ProductSpecificationMapper;
import com.gesmio.havlook.product_module.productSpecification.repository.ProductSpecificationRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.exceptions.ProductNotFoundException;
import com.gesmio.havlook.product_module.productSpecification.exceptions.ProductSpecificationAlreadyExistsException;
import com.gesmio.havlook.product_module.productSpecification.exceptions.ProductSpecificationNotFoundException;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import com.gesmio.havlook.product_module.product_base.service.ProductOwnershipValidator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductSpecificationServiceImpl
        implements ProductSpecificationService {

    private final ProductSpecificationRepository
            productSpecificationRepository;

    private final ProductRepository productRepository;

    private final ProductSpecificationMapper
            productSpecificationMapper;

    private final ProductOwnershipValidator ownershipValidator;

    // =========================================================
    // CREATE SPECIFICATION
    // =========================================================

    @Override
    public ProductSpecificationResponse createSpecification(
            Long productId,
            ProductSpecificationCreateRequest request) {

        ProductEntity productEntity =
                productRepository.findById(productId)
                        .orElseThrow(() ->
                                new ProductNotFoundException(
                                        "Product not found with id: "
                                                + productId
                                )
                        );

        ownershipValidator.validateProductOwnership(productEntity);

        String specificationName =
                request.getSpecificationName().trim();

        if (productSpecificationRepository
                .existsByProductEntity_IdAndSpecificationNameIgnoreCase(
                        productId,
                        specificationName)) {

            throw new ProductSpecificationAlreadyExistsException(
                    "Specification already exists for this product: "
                            + specificationName
            );
        }

        ProductSpecification specification =
                productSpecificationMapper.toEntity(request);

        specification.setProductEntity(productEntity);

        ProductSpecification savedSpecification =
                productSpecificationRepository.save(specification);

        return productSpecificationMapper.toResponse(
                savedSpecification
        );
    }

    // =========================================================
    // GET BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public ProductSpecificationResponse getSpecificationById(
            Long id) {

        ProductSpecification specification =
                productSpecificationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductSpecificationNotFoundException(
                                        "Product specification not found with id: "
                                                + id
                                )
                        );

        return productSpecificationMapper.toResponse(
                specification
        );
    }

    // =========================================================
    // GET BY PRODUCT
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<ProductSpecificationResponse>
    getSpecificationsByProductId(Long productId) {

        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(
                    "Product not found with id: "
                            + productId
            );
        }

        return productSpecificationRepository
                .findByProductEntity_IdOrderBySpecificationNameAsc(
                        productId
                )
                .stream()
                .map(productSpecificationMapper::toResponse)
                .toList();
    }

    // =========================================================
    // UPDATE
    // =========================================================

    @Override
    public ProductSpecificationResponse updateSpecification(
            Long id,
            ProductSpecificationUpdateRequest request) {

        ProductSpecification specification =
                productSpecificationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductSpecificationNotFoundException(
                                        "Product specification not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateProductOwnership(specification.getProductEntity());

        Long productId =
                specification.getProductEntity().getId();

        String specificationName =
                request.getSpecificationName().trim();

        if (productSpecificationRepository
                .existsByProductEntity_IdAndSpecificationNameIgnoreCaseAndIdNot(
                        productId,
                        specificationName,
                        id
                )) {

            throw new ProductSpecificationAlreadyExistsException(
                    "Specification already exists for this product: "
                            + specificationName
            );
        }

        productSpecificationMapper.updateEntity(
                request,
                specification
        );

        ProductSpecification updatedSpecification =
                productSpecificationRepository.save(
                        specification
                );

        return productSpecificationMapper.toResponse(
                updatedSpecification
        );
    }

    // =========================================================
    // DELETE
    // =========================================================

    @Override
    public void deleteSpecification(Long id) {

        ProductSpecification specification =
                productSpecificationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductSpecificationNotFoundException(
                                        "Product specification not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateProductOwnership(specification.getProductEntity());

        productSpecificationRepository.delete(specification);
    }
}