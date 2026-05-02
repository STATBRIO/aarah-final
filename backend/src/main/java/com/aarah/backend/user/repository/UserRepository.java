package com.aarah.backend.user.repository;

import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * UserRepository
 *
 * <p>
 * Repository interface for performing
 * database operations on User entity.
 * <p>
 * Spring Data JPA automatically provides
 * CRUD operations.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    @Query("""
            SELECT u FROM User u
            JOIN FETCH u.role
            WHERE u.email = :email
            """)
    Optional<User> findByEmail(@Param("email") String email);

    /**
     * Checks whether a user exists with the given email.
     *
     * <p>
     * This method is used during user registration to prevent
     * duplicate accounts with the same email address.
     * </p>
     *
     * @param email the email address to check
     * @return true if a user exists with the given email, otherwise false
     */
    boolean existsByEmail(String email);

    /**
     * Checks whether a user exists with the given phone number.
     *
     * <p>
     * Used to prevent duplicate registrations with the same phone number.
     * </p>
     *
     * @param phoneNumber the phone number to check
     * @return true if user exists, otherwise false
     */
    boolean existsByPhoneNumber(String phoneNumber);

    /**
     * Fetches user by phone number.
     *
     * @param phoneNumber the phone number
     * @return optional user
     */
    Optional<User> findByPhoneNumber(String phoneNumber);

    /**
     * Admin customer listing (users with role USER) with search.
     *
     * @param search optional text by first name, last name, email, or phone
     * @param pageable page request
     * @return customers page
     */
    @Query("""
            select u from User u
            join u.role r
            where r.name = 'USER'
              and (:status is null or u.status = :status)
              and (
                    :search is null or :search = '' or
                    lower(u.firstName) like lower(concat('%', :search, '%')) or
                    lower(u.lastName) like lower(concat('%', :search, '%')) or
                    lower(u.email) like lower(concat('%', :search, '%')) or
                    lower(u.phoneNumber) like lower(concat('%', :search, '%'))
                  )
            """)
    Page<User> findCustomers(@Param("search") String search,
                             @Param("status") UserStatus status,
                             Pageable pageable);

    /**
     * Same filters as {@link #findCustomers(String, UserStatus, Pageable)} without paging (admin analytics / in-memory sort).
     */
    @Query("""
            select u from User u
            join u.role r
            where r.name = 'USER'
              and (:status is null or u.status = :status)
              and (
                    :search is null or :search = '' or
                    lower(u.firstName) like lower(concat('%', :search, '%')) or
                    lower(u.lastName) like lower(concat('%', :search, '%')) or
                    lower(u.email) like lower(concat('%', :search, '%')) or
                    lower(u.phoneNumber) like lower(concat('%', :search, '%'))
                  )
            order by u.createdAt desc
            """)
    List<User> findCustomersList(@Param("search") String search, @Param("status") UserStatus status);

    @Query("""
            select count(u) from User u join u.role r
            where r.name = 'USER' and u.status = :status
            """)
    long countCustomersByStatus(@Param("status") UserStatus status);

    @Query("""
            select count(u) from User u join u.role r
            where r.name = 'USER' and u.createdAt >= :since
            """)
    long countCustomersCreatedSince(@Param("since") LocalDateTime since);

    @Query("""
            select u.id from User u join u.role r where r.name = 'USER'
            """)
    List<Long> findAllCustomerUserIds();

    /**
     * Counts all users by role name.
     *
     * @param roleName role name
     * @return count
     */
    @Query("""
            select count(u) from User u join u.role r
            where r.name = :roleName
            """)
    long countByRoleName(@Param("roleName") String roleName);
}