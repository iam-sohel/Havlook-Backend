
package com.gesmio.havlook.auth_module.repository;

import com.gesmio.havlook.auth_module.entity.RefreshToken;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    // NORMAL LOOKUP

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // LOCKED LOOKUP - REFRESH TOKEN ROTATION

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT rt
            FROM RefreshToken rt
            JOIN FETCH rt.user
            WHERE rt.tokenHash = :tokenHash
            """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    // ACTIVE TOKENS BY USER

    List<RefreshToken> findAllByUserIdAndRevokedFalse(
            Long userId
    );

    // ACTIVE TOKENS BY USER AND SESSION

    List<RefreshToken> findAllByUserIdAndSessionIdAndRevokedFalse(
            Long userId,
            String sessionId
    );

    // FIND ACTIVE SESSION

    Optional<RefreshToken> findFirstByUserIdAndSessionIdAndRevokedFalse(
            Long userId,
            String sessionId
    );

    // REVOKE ONE SESSION

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revoked = true,
                rt.revokedAt = :revokedAt,
                rt.updatedAt = :revokedAt
            WHERE rt.user.id = :userId
              AND rt.sessionId = :sessionId
              AND rt.revoked = false
            """)
    int revokeSession(
            @Param("userId") Long userId,
            @Param("sessionId") String sessionId,
            @Param("revokedAt") LocalDateTime revokedAt
    );

    // REVOKE ALL ACTIVE TOKENS

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revoked = true,
                rt.revokedAt = :revokedAt,
                rt.updatedAt = :revokedAt
            WHERE rt.user.id = :userId
              AND rt.revoked = false
            """)
    int revokeAllActiveTokens(
            @Param("userId") Long userId,
            @Param("revokedAt") LocalDateTime revokedAt
    );

    // DELETE ALL TOKENS

    void deleteAllByUserId(Long userId);

    @Modifying
    @Query("""
        update RefreshToken rt
           set rt.revoked = true, rt.revokedAt = :now
         where rt.user.id = :userId
           and rt.revoked = false
        """)
    int revokeAllActiveForUser(@Param("userId") Long userId,
                               @Param("now") LocalDateTime now);
}
