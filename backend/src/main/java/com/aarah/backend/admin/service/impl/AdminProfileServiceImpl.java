package com.aarah.backend.admin.service.impl;

import com.aarah.backend.admin.dto.AdminPasswordChangeRequest;
import com.aarah.backend.admin.dto.AdminProfilePatchRequest;
import com.aarah.backend.admin.dto.AdminProfileResponse;
import com.aarah.backend.admin.service.AdminProfileService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default admin profile implementation.
 */
@Service
public class AdminProfileServiceImpl implements AdminProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminProfileServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AdminProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));
        return map(user);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public AdminProfileResponse patchProfile(String email, AdminProfilePatchRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));
        String[] parts = request.getName().trim().split("\\s+", 2);
        user.setFirstName(parts[0]);
        user.setLastName(parts.length > 1 ? parts[1] : "");
        user.setEmail(request.getEmail().trim().toLowerCase());
        return map(userRepository.save(user));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void changePassword(String email, AdminPasswordChangeRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    private AdminProfileResponse map(User user) {
        String name = (user.getFirstName() + " " + user.getLastName()).trim();
        return new AdminProfileResponse(
                user.getId(),
                name,
                user.getEmail(),
                user.getPhoneNumber()
        );
    }
}
