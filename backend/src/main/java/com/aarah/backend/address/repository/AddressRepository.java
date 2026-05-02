package com.aarah.backend.address.repository;

import com.aarah.backend.address.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing {@link Address} entities.
 *
 * <p>
 * This repository provides database operations related to user addresses.
 * It extends {@link JpaRepository} which gives access to standard CRUD
 * operations without additional implementation.
 * </p>
 *
 * <p>
 * Custom query methods are also defined to retrieve addresses
 * associated with a specific user.
 * </p>
 */
public interface AddressRepository extends JpaRepository<Address, Long> {

    /**
     * Retrieves all addresses belonging to a specific user.
     *
     * @param userId ID of the user
     * @return list of addresses owned by the user
     */
    List<Address> findByUserId(Long userId);

    /**
     * Retrieves the default address of a specific user.
     *
     * @param userId ID of the user
     * @return optional default address
     */
    Optional<Address> findByUserIdAndIsDefaultTrue(Long userId);

}