package com.aarah.backend.role.repository;

import com.aarah.backend.role.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository for Role entity.
 */
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * Find role by name
     *
     * @param name role name
     * @return role
     */
    Optional<Role> findByName(String name);
}