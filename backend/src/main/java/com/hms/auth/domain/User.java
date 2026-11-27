package com.hms.auth.domain;

import com.hms.shared.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class User extends SoftDeletableEntity {

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "username", nullable = false, length = 100)
    private String username;

    @Column(name = "email_enc", nullable = false, columnDefinition = "VARBINARY(512)")
    private byte[] emailEnc;

    @Column(name = "email_hash", nullable = false, columnDefinition = "CHAR(64)")
    private String emailHash;

    @Column(name = "phone_enc", nullable = false, columnDefinition = "VARBINARY(256)")
    private byte[] phoneEnc;

    @Column(name = "phone_hash", nullable = false, columnDefinition = "CHAR(64)")
    private String phoneHash;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled = false;

    @Column(name = "mfa_secret_enc", columnDefinition = "VARBINARY(256)")
    private byte[] mfaSecretEnc;

    @Column(name = "failed_login_attempts", nullable = false)
    private byte failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    @Column(name = "preferred_locale", nullable = false, length = 10)
    private String preferredLocale = "en";

    @Version
    @Column(name = "version", nullable = false)
    private int version;
}
