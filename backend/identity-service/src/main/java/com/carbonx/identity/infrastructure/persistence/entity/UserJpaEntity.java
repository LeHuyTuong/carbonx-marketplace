package com.carbonx.identity.infrastructure.persistence.entity;

import com.carbonx.common.persistence.AuditableJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/** JPA row of {@code users}; timestamps stay database-managed (DEFAULT / ON UPDATE). */
@Entity
@Table(name = "users")
@Getter
@SuperBuilder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserJpaEntity extends AuditableJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true, length = 191)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", length = 191)
    private String fullName;

    @Column(name = "role", nullable = false, length = 32)
    private String role;

    @Column(name = "oauth_sub", length = 191)
    private String oauthSub;

    @Column(name = "status", nullable = false, length = 32)
    private String status;
}
