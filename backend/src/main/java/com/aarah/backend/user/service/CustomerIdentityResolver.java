package com.aarah.backend.user.service;

import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Resolves the canonical authenticated customer id for coupon enforcement and checkout.
 */
@Service
public class CustomerIdentityResolver {

    private final UserRepository userRepository;

    public CustomerIdentityResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<Long> resolveUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return resolveByEmail(userDetails.getUsername());
        }
        String name = authentication.getName();
        if (name != null && !name.isBlank() && !"anonymousUser".equalsIgnoreCase(name)) {
            return resolveByEmail(name);
        }
        return Optional.empty();
    }

    public User requireUser(Authentication authentication) {
        return resolveUserId(authentication)
                .flatMap(userRepository::findById)
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Authentication required"));
    }

    private Optional<Long> resolveByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmail(email.trim()).map(User::getId);
    }
}
