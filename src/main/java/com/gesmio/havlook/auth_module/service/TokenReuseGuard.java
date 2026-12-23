package com.gesmio.havlook.auth_module.service;

import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TokenReuseGuard {

    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllOnReuse(Long userId) {
        refreshTokenRepository.revokeAllActiveForUser(userId, LocalDateTime.now());
    }
}