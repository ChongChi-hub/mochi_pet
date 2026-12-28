package com.petcare.user.service;

import com.petcare.common.domain.UserStatus;
import com.petcare.common.security.ActiveAccountVerifier;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.user.repository.UserRepository;
import org.springframework.stereotype.Component;

/**
 * Local JPA-backed {@link ActiveAccountVerifier} inside the {@code identity} module.
 */
@Component
public class JpaActiveAccountVerifier implements ActiveAccountVerifier {

    private final UserRepository userRepository;

    public JpaActiveAccountVerifier(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public AccountVerificationResult verify(Long userId) {
        return userRepository.findById(userId)
                .map(user -> {
                    if (user.getStatus() != UserStatus.ACTIVE) {
                        return AccountVerificationResult.locked();
                    }
                    return AccountVerificationResult.active(
                            new AuthPrincipal(user.getId(), user.getEmail(), user.getRole())
                    );
                })
                .orElseGet(AccountVerificationResult::notFound);
    }
}
