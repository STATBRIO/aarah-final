package com.aarah.backend.user.entity;

import com.aarah.backend.common.entity.BaseEntity;
import com.aarah.backend.role.entity.Role;
import com.aarah.backend.user.enums.UserStatus;
import jakarta.persistence.*;

/**
 * User Entity
 *
 * <p>
 * Represents application users in the system.
 *
 * Each user can login, place orders,
 * manage cart, and update profile.
 *
 * This entity maps to the "users" table in the database.
 */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_email",        columnList = "email"),
    @Index(name = "idx_user_phone",        columnList = "phone_number"),
    @Index(name = "idx_user_status",       columnList = "status")
})
public class User extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role role;

    /**
     * Primary key of the user.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "phone_verified", nullable = false)
    private Boolean phoneVerified = false;

    /**
     * User first name.
     */
    @Column(name = "first_name", nullable = false)
    private String firstName;

    /**
     * User last name.
     */
    @Column(name = "last_name", nullable = false)
    private String lastName;

    /**
     * Unique email address used for login.
     */
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    /**
     * Encrypted password of the user.
     */
    @Column(name = "password", nullable = false)
    private String password;

    /**
     * Phone number of the user.
     */
    @Column(name = "phone_number", nullable = false, unique = true)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private UserStatus status = UserStatus.PENDING_VERIFICATION;

    @Column(name = "alt_phone")
    private String altPhone;

    @Column(name = "gender")
    private String gender;

    @Column(name = "dob")
    private String dob;

    @Column(name = "loyalty_tier")
    private String loyaltyTier;

    @Column(name = "tags")
    private String tags;

    @Column(name = "notes_json", columnDefinition = "TEXT")
    private String notesJson;

    public User() {
    }

    public Boolean getPhoneVerified() {
        return phoneVerified;
    }

    public void setPhoneVerified(Boolean phoneVerified) {
        this.phoneVerified = phoneVerified;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }


    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public String getAltPhone() {
        return altPhone;
    }

    public void setAltPhone(String altPhone) {
        this.altPhone = altPhone;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getDob() {
        return dob;
    }

    public void setDob(String dob) {
        this.dob = dob;
    }

    public String getLoyaltyTier() {
        return loyaltyTier;
    }

    public void setLoyaltyTier(String loyaltyTier) {
        this.loyaltyTier = loyaltyTier;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getNotesJson() {
        return notesJson;
    }

    public void setNotesJson(String notesJson) {
        this.notesJson = notesJson;
    }
}