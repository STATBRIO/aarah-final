package com.aarah.backend.address.entity;

import com.aarah.backend.user.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Entity representing a user's delivery address.
 *
 * <p>
 * A user can have multiple addresses saved in the system.
 * One address can optionally be marked as the default address.
 * This address will be used during checkout unless the user
 * selects another address.
 * </p>
 *
 * <p>
 * The address entity is linked to the {@link User} entity using
 * a many-to-one relationship.
 * </p>
 *
 * Table: addresses
 *
 * @author AARAH
 */
@Entity
@Table(name = "addresses")
public class Address {

    /**
     * Unique identifier for the address.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * User who owns this address.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * First name of the recipient.
     */
    @Column(name = "first_name", nullable = false)
    private String firstName;

    /**
     * Last name of the recipient.
     */
    @Column(name = "last_name", nullable = false)
    private String lastName;

    /**
     * Contact phone number for delivery.
     */
    @Column(name = "phone", nullable = false)
    private String phone;

    /**
     * Primary address line.
     */
    @Column(name = "address_line1", nullable = false)
    private String addressLine1;

    /**
     * Secondary address line (optional).
     */
    @Column(name = "address_line2")
    private String addressLine2;

    /**
     * City where the address is located.
     */
    @Column(name = "city", nullable = false)
    private String city;

    /**
     * State where the address is located.
     */
    @Column(name = "state", nullable = false)
    private String state;

    /**
     * Postal code / pincode.
     */
    @Column(name = "postal_code", nullable = false)
    private String postalCode;

    /**
     * Country of the address.
     */
    @Column(name = "country", nullable = false)
    private String country;

    /**
     * Indicates whether this is the default address of the user.
     */
    @Column(name = "is_default")
    private Boolean isDefault = false;

    /**
     * Timestamp when the address was created.
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * Timestamp when the address was last updated.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Default constructor required by JPA.
     */
    public Address() {
    }

    /* ==================== Getters and Setters ==================== */

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public Boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(Boolean aDefault) {
        isDefault = aDefault;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}