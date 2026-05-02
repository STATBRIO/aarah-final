package com.aarah.backend.config;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.role.entity.Role;
import com.aarah.backend.role.repository.RoleRepository;
import com.aarah.backend.user.enums.UserStatus;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * DataInitializer
 *
 * <p>
 * Initializes default roles and admin user at application startup.
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEFAULT_ADMIN_EMAIL = "admin@aarah.com";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123@321";
    private static final String DEFAULT_ADMIN_PHONE = "9344608717";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createRoles();
        createAdmin();
    }

    /**
     * Creates default roles if not present.
     */
    private void createRoles() {

        if (roleRepository.findByName("ADMIN").isEmpty()) {
            Role admin = new Role();
            admin.setName("ADMIN");
            roleRepository.save(admin);
        }

        if (roleRepository.findByName("USER").isEmpty()) {
            Role user = new Role();
            user.setName("USER");
            roleRepository.save(user);
        }
    }

    /**
     * Creates default admin user if not present.
     */
    private void createAdmin() {
        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new RuntimeException("ADMIN role not found"));

        User admin = userRepository.findByEmail(DEFAULT_ADMIN_EMAIL).orElse(null);
        if (admin == null) {
            admin = new User();
            admin.setFirstName("Admin");
            admin.setLastName("Aarah");
            admin.setEmail(DEFAULT_ADMIN_EMAIL);
            admin.setPassword(passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD));
            admin.setPhoneNumber(DEFAULT_ADMIN_PHONE);
            admin.setPhoneVerified(true);
            admin.setStatus(UserStatus.ACTIVE);
            admin.setRole(adminRole);
            userRepository.save(admin);
            log.info("bootstrap_admin_created email={}", DEFAULT_ADMIN_EMAIL);
            return;
        }

        boolean updated = false;
        if (admin.getRole() == null || !"ADMIN".equalsIgnoreCase(admin.getRole().getName())) {
            admin.setRole(adminRole);
            updated = true;
        }
        if (admin.getStatus() != UserStatus.ACTIVE) {
            admin.setStatus(UserStatus.ACTIVE);
            updated = true;
        }
        if (admin.getPhoneVerified() == null || !admin.getPhoneVerified()) {
            admin.setPhoneVerified(true);
            updated = true;
        }
        if (admin.getPhoneNumber() == null || admin.getPhoneNumber().isBlank()) {
            admin.setPhoneNumber(DEFAULT_ADMIN_PHONE);
            updated = true;
        }

        // Controlled fallback for testing: sync default admin password if mismatched.
        if (!passwordEncoder.matches(DEFAULT_ADMIN_PASSWORD, admin.getPassword())) {
            admin.setPassword(passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD));
            updated = true;
            log.warn("bootstrap_admin_password_synced email={}", DEFAULT_ADMIN_EMAIL);
        }

        if (updated) {
            userRepository.save(admin);
            log.info("bootstrap_admin_updated email={} role={} status={} phoneVerified={}",
                    admin.getEmail(),
                    admin.getRole() != null ? admin.getRole().getName() : "null",
                    admin.getStatus(),
                    admin.getPhoneVerified());
        }
    }
}