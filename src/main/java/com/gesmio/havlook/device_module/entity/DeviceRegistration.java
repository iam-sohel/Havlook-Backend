
package com.gesmio.havlook.device_module.entity;

import com.gesmio.havlook.user_module.entity.User;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "device_registrations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_device_token_environment",
                        columnNames = {
                                "device_token",
                                "app_environment"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_device_user_id",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_device_active",
                        columnList = "is_active"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeviceRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Registered user
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private User user;

    // Platform-specific push notification token
    @Column(
            name = "device_token",
            nullable = false,
            length = 512
    )
    private String deviceToken;

    // Supported platforms: IOS, ANDROID, WEB
    @Column(
            name = "platform",
            nullable = false,
            length = 20
    )
    private String platform;

    // DEVELOPMENT / STAGING / PRODUCTION
    @Column(
            name = "app_environment",
            nullable = false,
            length = 20
    )
    private String appEnvironment;

    @Column(
            name = "app_version",
            length = 30
    )
    private String appVersion;

    // Device registration status
    @Builder.Default
    @Column(
            name = "is_active",
            nullable = false
    )
    private Boolean active = true;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.lastSeenAt == null) {
            this.lastSeenAt = now;
        }

        if (this.active == null) {
            this.active = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
