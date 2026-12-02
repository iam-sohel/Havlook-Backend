package com.gesmio.havlook.seller_module.sellerVerification.mapper;

import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.sellerVerification.dto.SellerVerificationResponse;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.user_module.entity.User;
import org.springframework.stereotype.Component;

@Component
public class SellerVerificationMapper {

    public SellerVerificationResponse toResponse(SellerVerification verification) {
        return toDto(verification);
    }

    public static SellerVerificationResponse toDto(SellerVerification verification) {
        if (verification == null) {
            return null;
        }

        Seller seller = verification.getSeller();
        User user = seller != null ? seller.getUser() : null;

        return SellerVerificationResponse.builder()
                .id(verification.getId())
                .sellerId(seller != null ? seller.getId() : null)
                .businessName(seller != null ? seller.getBusinessName() : null)
                .email(user != null ? user.getEmail() : null)
                .phone(user != null ? user.getPhone() : null)
                .sellerVerified(seller != null && seller.isVerified())
                .sellerActive(seller != null && seller.isActive())
                .overallStatus(verification.getOverallStatus())
                .emailStatus(verification.getEmailStatus())
                .emailResult(verification.getEmailResult())
                .mobileStatus(verification.getMobileStatus())
                .mobileResult(verification.getMobileResult())
                .panStatus(verification.getPanStatus())
                .panResult(verification.getPanResult())
                .gstinStatus(verification.getGstinStatus())
                .gstinResult(verification.getGstinResult())
                .startedAt(verification.getStartedAt())
                .completedAt(verification.getCompletedAt())
                .reviewedAt(verification.getReviewedAt())
                .reviewedBy(verification.getReviewedBy())
                .rejectionReason(verification.getRejectionReason())
                .createdAt(verification.getCreatedAt())
                .updatedAt(verification.getUpdatedAt())
                .build();
    }
}
