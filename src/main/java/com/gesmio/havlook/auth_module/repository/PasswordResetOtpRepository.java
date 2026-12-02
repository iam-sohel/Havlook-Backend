package com.gesmio.havlook.auth_module.repository;

import com.gesmio.havlook.auth_module.entity.PasswordResetOtp;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PasswordResetOtpRepository
        extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp>
    findTopByEmailOrderByCreatedAtDesc(String email);

    Optional<PasswordResetOtp>
    findTopByPhoneOrderByCreatedAtDesc(String phone);

    Optional<PasswordResetOtp>
    findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(
            String email
    );

    Optional<PasswordResetOtp>
    findTopByPhoneAndVerifiedFalseOrderByCreatedAtDesc(
            String phone
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM PasswordResetOtp p
        WHERE LOWER(p.email) = LOWER(:email)
          AND p.verified = false
        ORDER BY p.createdAt DESC
        """)
    List<PasswordResetOtp> findUnverifiedByEmailForUpdate(
            @Param("email") String email
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM PasswordResetOtp p
        WHERE p.phone = :phone
          AND p.verified = false
        ORDER BY p.createdAt DESC
        """)
    List<PasswordResetOtp> findUnverifiedByPhoneForUpdate(
            @Param("phone") String phone
    );

    Optional<PasswordResetOtp>
    findByResetTokenHash(String resetTokenHash);

    void deleteByEmail(String email);

    void deleteByPhone(String phone);
}