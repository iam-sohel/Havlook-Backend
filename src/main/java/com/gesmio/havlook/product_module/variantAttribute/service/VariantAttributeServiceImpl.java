package com.gesmio.havlook.product_module.variantAttribute.service;

import com.gesmio.havlook.product_module.variantAttribute.dto.VariantAttributeCreateRequest;
import com.gesmio.havlook.product_module.variantAttribute.dto.VariantAttributeResponse;
import com.gesmio.havlook.product_module.variantAttribute.dto.VariantAttributeUpdateRequest;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.exceptions.ProductVariantNotFoundException;
import com.gesmio.havlook.product_module.variantAttribute.exceptions.VariantAttributeAlreadyExistsException;
import com.gesmio.havlook.product_module.variantAttribute.exceptions.VariantAttributeNotFoundException;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.variantAttribute.entity.VariantAttributeEntity;
import com.gesmio.havlook.product_module.variantAttribute.mapper.VariantAttributeMapper;
import com.gesmio.havlook.product_module.variantAttribute.repository.VariantAttributeRepository;
import com.gesmio.havlook.product_module.product_base.service.ProductOwnershipValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class VariantAttributeServiceImpl
        implements VariantAttributeService {

    private final VariantAttributeRepository variantAttributeRepository;
    private final ProductVariantRepository productVariantRepository;
    private final VariantAttributeMapper variantAttributeMapper;
    private final ProductOwnershipValidator ownershipValidator;

    // =========================================================
    // CREATE
    // =========================================================

    @Override
    public VariantAttributeResponse createAttribute(
            Long variantId,
            VariantAttributeCreateRequest request) {

        ProductVariantEntity variant =
                productVariantRepository.findById(variantId)
                        .orElseThrow(() ->
                                new ProductVariantNotFoundException(
                                        "Product variant not found with id: "
                                                + variantId
                                )
                        );

        ownershipValidator.validateVariantOwnership(variant);

        String attributeName =
                request.getAttributeName().trim();

        String attributeValue =
                request.getAttributeValue().trim();

        if (variantAttributeRepository
                .existsByVariantIdAndAttributeNameIgnoreCase(
                        variantId,
                        attributeName)) {

            throw new VariantAttributeAlreadyExistsException(
                    "Attribute already exists for this variant: "
                            + attributeName
            );
        }

        VariantAttributeEntity attribute =
                variantAttributeMapper.toEntity(request);

        attribute.setVariant(variant);

        VariantAttributeEntity savedAttribute =
                variantAttributeRepository.save(attribute);

        return variantAttributeMapper.toResponse(
                savedAttribute
        );
    }

    // =========================================================
    // GET BY ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public VariantAttributeResponse getAttributeById(
            Long id) {

        VariantAttributeEntity attribute =
                variantAttributeRepository.findById(id)
                        .orElseThrow(() ->
                                new VariantAttributeNotFoundException(
                                        "Variant attribute not found with id: "
                                                + id
                                )
                        );

        return variantAttributeMapper.toResponse(attribute);
    }

    // =========================================================
    // GET BY VARIANT
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<VariantAttributeResponse> getAttributesByVariant(
            Long variantId) {

        if (!productVariantRepository.existsById(variantId)) {
            throw new ProductVariantNotFoundException(
                    "Product variant not found with id: "
                            + variantId
            );
        }

        return variantAttributeRepository
                .findByVariantIdOrderByAttributeNameAsc(variantId)
                .stream()
                .map(variantAttributeMapper::toResponse)
                .toList();
    }

    // =========================================================
    // UPDATE
    // =========================================================

    @Override
    public VariantAttributeResponse updateAttribute(
            Long id,
            VariantAttributeUpdateRequest request) {

        VariantAttributeEntity attribute =
                variantAttributeRepository.findById(id)
                        .orElseThrow(() ->
                                new VariantAttributeNotFoundException(
                                        "Variant attribute not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateVariantOwnership(attribute.getVariant());

        Long variantId =
                attribute.getVariant().getId();

        String attributeName =
                request.getAttributeName().trim();

        if (variantAttributeRepository
                .existsByVariantIdAndAttributeNameIgnoreCaseAndIdNot(
                        variantId,
                        attributeName,
                        id)) {

            throw new VariantAttributeAlreadyExistsException(
                    "Attribute already exists for this variant: "
                            + attributeName
            );
        }

        variantAttributeMapper.updateEntity(
                request,
                attribute
        );

        VariantAttributeEntity updatedAttribute =
                variantAttributeRepository.save(attribute);

        return variantAttributeMapper.toResponse(
                updatedAttribute
        );
    }

    // =========================================================
    // DELETE
    // =========================================================

    @Override
    public void deleteAttribute(Long id) {

        VariantAttributeEntity attribute =
                variantAttributeRepository.findById(id)
                        .orElseThrow(() ->
                                new VariantAttributeNotFoundException(
                                        "Variant attribute not found with id: "
                                                + id
                                )
                        );

        ownershipValidator.validateVariantOwnership(attribute.getVariant());

        variantAttributeRepository.delete(attribute);
    }
}