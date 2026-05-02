package com.aarah.backend.address.dto;

/**
 * Data Transfer Object used to return address information
 * to the client.
 *
 * <p>
 * This DTO represents the response body sent to the frontend
 * when retrieving user addresses.
 * </p>
 *
 * Example APIs using this response:
 *
 * GET /api/addresses
 * POST /api/addresses
 * PUT /api/addresses/{id}
 *
 * <p>
 * Internal fields such as user object, createdAt, updatedAt
 * are intentionally not exposed to the client.
 * </p>
 */
public class AddressResponse {

    /**
     * Unique identifier of the address.
     */
    private Long id;

    /**
     * First name of the address recipient.
     */
    private String firstName;

    /**
     * Last name of the address recipient.
     */
    private String lastName;

    /**
     * Contact phone number for delivery.
     */
    private String phone;

    /**
     * Primary address line.
     */
    private String addressLine1;

    /**
     * Secondary address line (optional).
     */
    private String addressLine2;

    /**
     * City of the address.
     */
    private String city;

    /**
     * State of the address.
     */
    private String state;

    /**
     * Postal code / pincode.
     */
    private String postalCode;

    /**
     * Country name.
     */
    private String country;

    /**
     * Indicates whether this address is the default address.
     */
    private Boolean isDefault;

    /**
     * Default constructor.
     */
    public AddressResponse() {
    }

    /* ==================== Getters and Setters ==================== */

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
}