
package com.gesmio.havlook.user_module.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
        name = "users",
        indexes = {
                @Index(name = "idx_users_email", columnList = "email"),
                @Index(name = "idx_users_phone", columnList = "phone"),
                @Index(name = "idx_users_role_id", columnList = "role_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email", nullable = true, unique = true, length = 150)
    private String email;

    @Column(name = "phone", nullable = true, unique = true, length = 20)
    private String phone;

    @JsonIgnore
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Builder.Default
    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @JsonIgnore
    @Builder.Default
    @Column(
            name = "token_version",
            nullable = false,
            columnDefinition = "integer default 0"
    )
    private Integer tokenVersion = 0;

    @Builder.Default
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Returns the effective token version.
     * Handles null values safely.
     */
    public int getEffectiveTokenVersion() {
        return Objects.requireNonNullElse(tokenVersion, 0);
    }

    /**
     * Increments token version to invalidate
     * previously issued access tokens.
     */
    public void incrementTokenVersion() {
        this.tokenVersion = getEffectiveTokenVersion() + 1;
    }
}
