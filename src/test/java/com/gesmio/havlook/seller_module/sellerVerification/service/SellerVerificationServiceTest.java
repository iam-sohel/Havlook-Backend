package com.gesmio.havlook.seller_module.sellerVerification.service;

import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import com.gesmio.havlook.seller_module.sellerKyc.repository.SellerKycRepository;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerificationStatus;
import com.gesmio.havlook.seller_module.sellerVerification.exceptions.SellerVerificationNotFoundException;
import com.gesmio.havlook.seller_module.sellerVerification.repository.SellerVerificationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SellerVerificationService Unit Tests")
class SellerVerificationServiceTest {

    @InjectMocks
    private SellerVerificationService sellerVerificationService;

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private SellerKycRepository sellerKycRepository;

    @Mock
    private SellerVerificationRepository sellerVerificationRepository;

    @Test
    @DisplayName("getVerificationByUserId should resolve Seller by userId before querying verification")
    void getVerificationByUserId_shouldResolveSellerId() {
        Seller seller = new Seller();
        seller.setId(42L);
        SellerVerification expected = SellerVerification.builder()
                .id(7L)
                .overallStatus(SellerVerificationStatus.APPROVED)
                .build();

        when(sellerRepository.findByUserId(3L)).thenReturn(Optional.of(seller));
        when(sellerVerificationRepository.findBySellerId(42L)).thenReturn(Optional.of(expected));

        SellerVerification actual = sellerVerificationService.getVerificationByUserId(3L);

        assertThat(actual.getId()).isEqualTo(7L);
        verify(sellerVerificationRepository).findBySellerId(42L);
    }

    @Test
    @DisplayName("getVerificationByUserId should throw SellerVerificationNotFoundException when missing")
    void getVerificationByUserId_missing_shouldThrowNotFound() {
        Seller seller = new Seller();
        seller.setId(42L);

        when(sellerRepository.findByUserId(3L)).thenReturn(Optional.of(seller));
        when(sellerVerificationRepository.findBySellerId(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sellerVerificationService.getVerificationByUserId(3L))
                .isInstanceOf(SellerVerificationNotFoundException.class);
    }
}
