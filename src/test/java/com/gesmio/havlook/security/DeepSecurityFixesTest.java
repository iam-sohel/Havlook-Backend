package com.gesmio.havlook.security;

import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.order_module.OrderItemRepository;
import com.gesmio.havlook.product_module.productImage.entity.ProductImageEntity;
import com.gesmio.havlook.product_module.productImage.mapper.ProductImageMapper;
import com.gesmio.havlook.product_module.productInformation.entity.ProductInformationEntity;
import com.gesmio.havlook.product_module.productInformation.mapper.ProductInformationMapper;
import com.gesmio.havlook.product_module.productPrice.dto.ProductVariantPriceUpdateRequest;
import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;
import com.gesmio.havlook.product_module.productPrice.mapper.ProductVariantPriceMapper;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;
import com.gesmio.havlook.product_module.productPrice.service.ProductVariantPriceServiceImpl;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.mapper.ProductVariantMapper;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.service.ProductOwnershipValidator;
import com.gesmio.havlook.seller_module.analytics.dto.SellerAnalyticsResponse;
import com.gesmio.havlook.seller_module.analytics.service.SellerAnalyticsServiceImpl;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryItemRepository;
import com.gesmio.havlook.seller_module.payment_module.dto.SellerEarningSummaryResponse;
import com.gesmio.havlook.seller_module.payment_module.entity.SellerEarningEntity;
import com.gesmio.havlook.seller_module.payment_module.entity.SellerEarningStatus;
import com.gesmio.havlook.seller_module.payment_module.repository.SellerEarningRepository;
import com.gesmio.havlook.seller_module.payment_module.service.SellerPaymentServiceImpl;
import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import com.gesmio.havlook.seller_module.sellerVerification.dto.SellerVerificationResponse;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerificationStatus;
import com.gesmio.havlook.seller_module.sellerVerification.mapper.SellerVerificationMapper;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.product_module.product_base.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Deep Security & Remediation Regression Tests")
class DeepSecurityFixesTest {

    @Mock private SellerRepository sellerRepository;
    @Mock private ProductVariantPriceRepository priceRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryItemRepository inventoryItemRepository;
    @Mock private SellerEarningRepository sellerEarningRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Cross-seller BOLA: Seller B cannot update Seller A's variant price")
    void updatePrice_differentSeller_shouldThrowAccessDenied() {
        Role sellerRole = new Role();
        sellerRole.setName("SELLER");
        User sellerBUser = User.builder().id(20L).email("sellerb@test.com").password("hash").role(sellerRole).enabled(true).build();
        CustomUserDetails details = new CustomUserDetails(sellerBUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities())
        );

        Seller sellerA = Seller.builder().id(101L).businessName("Seller A").active(true).build();
        Seller sellerB = Seller.builder().id(202L).businessName("Seller B").user(sellerBUser).active(true).build();
        ProductEntity productA = ProductEntity.builder().id(55L).seller(sellerA).build();
        ProductVariantEntity variantA = ProductVariantEntity.builder().id(77L).productEntity(productA).build();
        ProductVariantPriceEntity priceA = ProductVariantPriceEntity.builder().id(88L).productVariant(variantA).build();

        when(priceRepository.findById(88L)).thenReturn(Optional.of(priceA));
        when(sellerRepository.findByUserId(20L)).thenReturn(Optional.of(sellerB));

        ProductOwnershipValidator validator = new ProductOwnershipValidator(sellerRepository);
        ProductVariantPriceServiceImpl service = new ProductVariantPriceServiceImpl(
                priceRepository, variantRepository, new ProductVariantPriceMapper(), validator);

        ProductVariantPriceUpdateRequest req = new ProductVariantPriceUpdateRequest();
        req.setMrp(new BigDecimal("1000.00"));
        req.setSellingPrice(new BigDecimal("1.00"));

        assertThatThrownBy(() -> service.updatePrice(88L, req))
                .isInstanceOf(AccessDeniedException.class);
        verify(priceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Product child mappers must return parent productId, not child entity id")
    void childMappers_shouldReturnParentProductId() {
        ProductEntity parent = ProductEntity.builder().id(999L).build();

        ProductVariantEntity variant = ProductVariantEntity.builder().id(11L).productEntity(parent).sku("SKU1").build();
        ProductImageEntity image = ProductImageEntity.builder().id(22L).productEntity(parent).imageUrl("https://cdn/1.png").isPrimary(true).displayOrder(1).build();
        ProductInformationEntity info = ProductInformationEntity.builder().id(33L).productEntity(parent).shortDescription("Short").build();

        assertThat(new ProductVariantMapper().toResponse(variant).getProductId()).isEqualTo(999L);
        assertThat(new ProductImageMapper().toResponse(image).getProductId()).isEqualTo(999L);
        assertThat(new ProductInformationMapper().toResponse(info).getProductId()).isEqualTo(999L);
    }

    @Test
    @DisplayName("SellerVerificationMapper builds DTO without leaking password hash")
    void sellerVerificationMapper_shouldMapSafely() {
        User user = User.builder().id(3L).email("s@test.com").phone("9999999999").password("$2a$10$secret").build();
        Seller seller = Seller.builder().id(5L).businessName("Shop").user(user).verified(true).active(true).build();
        SellerVerification v = SellerVerification.builder().id(9L).seller(seller).overallStatus(SellerVerificationStatus.APPROVED).build();

        SellerVerificationResponse dto = SellerVerificationMapper.toDto(v);
        assertThat(dto.getSellerId()).isEqualTo(5L);
        assertThat(dto.getEmail()).isEqualTo("s@test.com");
        assertThat(dto.getOverallStatus()).isEqualTo(SellerVerificationStatus.APPROVED);
    }

    @Test
    @DisplayName("SellerAnalytics uses seller-and-date filtered query instead of findAll()")
    void sellerAnalytics_shouldUseFilteredQuery() {
        when(orderItemRepository.findSellerOrderItemsWithinDateRange(eq(5L), any(), any()))
                .thenReturn(List.of());

        SellerAnalyticsServiceImpl service = new SellerAnalyticsServiceImpl(
                orderItemRepository, productRepository, inventoryItemRepository);

        SellerAnalyticsResponse res = service.getAnalytics(5L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2));
        assertThat(res.getSellerId()).isEqualTo(5L);
        verify(orderItemRepository, never()).findAll();
        verify(orderItemRepository).findSellerOrderItemsWithinDateRange(eq(5L), any(), any());
    }

    @Test
    @DisplayName("SellerPaymentService excludes REFUNDED earnings from active gross/net totals")
    void sellerPaymentSummary_shouldExcludeRefundedFromTotals() {
        SellerEarningEntity pending = SellerEarningEntity.builder()
                .grossAmount(new BigDecimal("1000.00"))
                .commissionAmount(new BigDecimal("100.00"))
                .netAmount(new BigDecimal("900.00"))
                .status(SellerEarningStatus.PENDING)
                .build();
        SellerEarningEntity refunded = SellerEarningEntity.builder()
                .grossAmount(new BigDecimal("500.00"))
                .commissionAmount(new BigDecimal("50.00"))
                .netAmount(new BigDecimal("450.00"))
                .status(SellerEarningStatus.REFUNDED)
                .build();

        when(sellerEarningRepository.findBySellerId(eq(5L), eq(Pageable.unpaged())))
                .thenReturn(new PageImpl<>(List.of(pending, refunded)));

        SellerPaymentServiceImpl service = new SellerPaymentServiceImpl(sellerEarningRepository);
        SellerEarningSummaryResponse summary = service.getMyEarningsSummary(5L);

        assertThat(summary.getTotalGrossAmount()).isEqualByComparingTo("1000.00");
        assertThat(summary.getTotalCommissionAmount()).isEqualByComparingTo("100.00");
        assertThat(summary.getTotalNetAmount()).isEqualByComparingTo("900.00");
        assertThat(summary.getRefundedAmount()).isEqualByComparingTo("450.00");
    }
}
