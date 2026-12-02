package com.gesmio.havlook.product_module.productInformation.service;

import com.gesmio.havlook.product_module.productInformation.exceptions.ProductInformationAlreadyExistsException;
import com.gesmio.havlook.product_module.productInformation.exceptions.ProductInformationNotFoundException;
import com.gesmio.havlook.product_module.product_base.exceptions.ProductNotFoundException;

import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationCreateRequest;
import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationResponse;
import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationUpdateRequest;
import com.gesmio.havlook.product_module.productInformation.entity.ProductInformationEntity;
import com.gesmio.havlook.product_module.productInformation.mapper.ProductInformationMapper;
import com.gesmio.havlook.product_module.productInformation.repository.ProductInformationRepository;

import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import com.gesmio.havlook.product_module.product_base.service.ProductOwnershipValidator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductInformationServiceImpl
        implements ProductInformationService {

    private final ProductInformationRepository productInformationRepository;
    private final ProductRepository productRepository;
    private final ProductInformationMapper productInformationMapper;
    private final ProductOwnershipValidator ownershipValidator;


    // =========================================================
    // CREATE
    // =========================================================

    @Override
    public ProductInformationResponse createInformation(
            Long productId,
            ProductInformationCreateRequest request
    ) {

        ProductEntity productEntity =
                productRepository.findById(productId)
                        .orElseThrow(() ->
                                new ProductNotFoundException(
                                        "Product not found with id: "
                                                + productId
                                )
                        );

        ownershipValidator.validateProductOwnership(productEntity);


        if (productInformationRepository
                .existsByProductEntity_Id(productId)) {

            throw new ProductInformationAlreadyExistsException(
                    "Product information already exists for product id: "
                            + productId
            );
        }


        ProductInformationEntity information =
                productInformationMapper.toEntity(request);

        information.setProductEntity(productEntity);


        ProductInformationEntity savedInformation =
                productInformationRepository.save(
                        information
                );


        return productInformationMapper.toResponse(
                savedInformation
        );
    }


    // =========================================================
    // GET BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public ProductInformationResponse getInformationById(
            Long id
    ) {

        ProductInformationEntity information =
                productInformationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductInformationNotFoundException(
                                        "Product information not found with id: "
                                                + id
                                )
                        );


        return productInformationMapper.toResponse(
                information
        );
    }


    // =========================================================
    // GET BY PRODUCT
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public ProductInformationResponse getInformationByProductId(
            Long productId
    ) {

        if (!productRepository.existsById(productId)) {

            throw new ProductNotFoundException(
                    "Product not found with id: "
                            + productId
            );
        }


        ProductInformationEntity information =
                productInformationRepository
                        .findByProductEntity_Id(productId)
                        .orElseThrow(() ->
                                new ProductInformationNotFoundException(
                                        "Product information not found for product id: "
                                                + productId
                                )
                        );


        return productInformationMapper.toResponse(
                information
        );
    }


    // =========================================================
    // UPDATE
    // =========================================================

    @Override
    public ProductInformationResponse updateInformation(
            Long id,
            ProductInformationUpdateRequest request
    ) {

        ProductInformationEntity information =
                productInformationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductInformationNotFoundException(
                                        "Product information not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateProductOwnership(information.getProductEntity());


        productInformationMapper.updateEntity(
                request,
                information
        );


        ProductInformationEntity updatedInformation =
                productInformationRepository.save(
                        information
                );


        return productInformationMapper.toResponse(
                updatedInformation
        );
    }


    // =========================================================
    // DELETE
    // =========================================================

    @Override
    public void deleteInformation(Long id) {

        ProductInformationEntity information =
                productInformationRepository.findById(id)
                        .orElseThrow(() ->
                                new ProductInformationNotFoundException(
                                        "Product information not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateProductOwnership(information.getProductEntity());


        productInformationRepository.delete(
                information
        );
    }
}