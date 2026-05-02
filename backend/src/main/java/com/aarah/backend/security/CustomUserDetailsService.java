package com.aarah.backend.security;

import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.enums.UserStatus;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Loads users for Spring Security; maps DB roles to {@code ROLE_*} authorities.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        String authority = mapToAuthority(
                user.getRole() != null ? user.getRole().getName() : null);
        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority(authority));

        if (log.isDebugEnabled()) {
            log.debug("Authenticated principal [{}] authorities: {}", email, authorities);
        }

        return org.springframework.security.core.userdetails.User
                .builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .disabled(user.getStatus() != UserStatus.ACTIVE)
                .authorities(authorities)
                .build();
    }

    /**
     * Delegates to shared mapper so role → authority rules stay in one place.
     */
    private String mapToAuthority(String roleName) {
        return RoleAuthorityMapper.mapToAuthority(roleName);
    }
}
