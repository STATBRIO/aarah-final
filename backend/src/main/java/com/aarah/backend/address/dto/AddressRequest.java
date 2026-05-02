package com.aarah.backend.address.dto;

/**
 * Data Transfer Object used when creating or updating a user's address.
 *
 * <p>
 * This DTO represents the request body received from the client
 * when a user creates or updates an address.
 * </p>
 *
 * <p>
 * It does not contain internal fields such as:
 * - id
 * - userId
 * - createdAt
 * - updatedAt
 *
 * These values are managed internally by the backend.
 * </p>
 *
 * Example API:
 *
 * POST /api/addresses
 *
 * {
 *   "firstName": "Rahul",
 *   "lastName": "Sharma",
 *   "phone": "9876543210",
 *   "addressLine1": "123 Lotus Apartment",
 *   "addressLine2": "Worli",
 *   "city": "Mumbai",
 *   "state": "Maharashtra",
 *   "postalCode": "400018",
 *   "country": "India",
 *   "isDefault": true
 * }
 */
public class AddressRequest {

    /**
     * First name of the address recipient.
     */
    private String firstName;

    /**
     * Last name of the address recipient.
     */
    private String lastName;

    /**
     * Phone number used for delivery contact.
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
     * City where the address is located.
     */
    private String city;

    /**
     * State where the address is located.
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
     * Indicates whether this address should be the default address.
     */
    private Boolean isDefault;

    /**
     * Default constructor.
     */
    public AddressRequest() {
    }

    /* ==================== Getters and Setters ==================== */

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