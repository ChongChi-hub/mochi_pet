package com.petcare.auth.service;

import com.petcare.auth.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Auth-module boundary service for revoking all active refresh sessions of a user.
 */
@Service
public class SessionRevocationService {

    private final RefreshTokenRepository refreshTokenRepository;

    public SessionRevocationService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public int revokeAllSessionsForUser(Long userId) {
        return refreshTokenRepository.revokeAllByUserId(userId);
    }
}
