package com.gesmio.havlook.product_module.product_base.service;

import com.gesmio.havlook.brand_module.repository.BrandRepository;
import com.gesmio.havlook.category_module.repository.CategoryRepository;
import com.gesmio.havlook.product_module.productImage.repository.ProductImageRepository;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;
import com.gesmio.havlook.product_module.productSpecification.repository.ProductSpecificationRepository;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductStatus;
import com.gesmio.havlook.product_module.product_base.exceptions.ProductValidationException;
import com.gesmio.havlook.product_module.product_base.mapper.ProductMapper;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import com.gesmio.havlook.product_module.variantAttribute.repository.VariantAttributeRepository;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryItemRepository;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import com.gesmio.havlook.subcategory_module.repository.SubCategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductServiceImpl Search Unit Tests")
class ProductServiceSearchTest {

    @InjectMocks
    private ProductServiceImpl productService;

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private SubCategoryRepository subCategoryRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private SellerRepository sellerRepository;
    @Mock private ProductMapper productMapper;
    @Mock private ProductImageRepository productImageRepository;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private ProductVariantPriceRepository productVariantPriceRepository;
    @Mock private ProductSpecificationRepository productSpecificationRepository;
    @Mock private VariantAttributeRepository variantAttributeRepository;
    @Mock private InventoryItemRepository inventoryItemRepository;
    @Mock private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("searchProducts should reject single-character keywords to prevent full-table scans")
    void searchProducts_shortKeyword_shouldThrowValidation() {
        assertThatThrownBy(() -> productService.searchProducts("a"))
                .isInstanceOf(ProductValidationException.class)
                .hasMessageContaining("at least 2 characters");
    }

    @Test
    @DisplayName("searchProducts should cap results to 50 items via Pageable")
    void searchProducts_validKeyword_shouldUseCappedPageable() {
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(productRepository.searchByKeyword(eq("livpure"), eq(ProductStatus.ACTIVE), pageableCaptor.capture()))
                .thenReturn(List.of());

        assertThat(productService.searchProducts(" livpure ")).isEmpty();

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(0);
        assertThat(captured.getPageSize()).isEqualTo(50);
        verify(productRepository).searchByKeyword(eq("livpure"), eq(ProductStatus.ACTIVE), eq(captured));
    }
}
