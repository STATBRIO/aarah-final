package com.aarah.backend.role.entity;

import jakarta.persistence.*;

/**
 * Role entity representing user authorization roles.
 *
 * Example roles:
 * USER
 * ADMIN
 */
@Entity
@Table(name = "roles")
public class Role {

    /**
     * Primary key of role
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Role name
     */
    @Column(nullable = false, unique = true)
    private String name;

    public Role() {}

    public Role(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}