package com.gesmio.havlook.seller_module.sellerVerification.repository;

import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SellerVerificationRepository
        extends JpaRepository<SellerVerification, Long> {

    @EntityGraph(attributePaths = {"seller", "seller.user"})
    Optional<SellerVerification> findBySellerId(Long sellerId);

    boolean existsBySellerId(Long sellerId);

    @EntityGraph(attributePaths = {"seller", "seller.user"})
    Optional<SellerVerification> findBySellerIdAndOverallStatus(
            Long sellerId,
            SellerVerificationStatus overallStatus
    );

    @Override
    @EntityGraph(attributePaths = {"seller", "seller.user"})
    Page<SellerVerification> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "seller.user"})
    Page<SellerVerification> findAllByOverallStatus(
            SellerVerificationStatus overallStatus,
            Pageable pageable
    );
}