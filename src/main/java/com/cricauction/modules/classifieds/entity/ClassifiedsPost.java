package com.cricauction.modules.classifieds.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "classifieds_posts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_classifieds_post_public_id", columnNames = {"public_id"})
        },
        indexes = {
                @Index(name = "idx_classifieds_user", columnList = "user_id"),
                @Index(name = "idx_classifieds_type", columnList = "post_type"),
                @Index(name = "idx_classifieds_city", columnList = "city"),
                @Index(name = "idx_classifieds_status", columnList = "status"),
                @Index(name = "idx_classifieds_featured", columnList = "is_featured")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassifiedsPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "post_type", nullable = false, length = 50)
    @Builder.Default
    private String postType = "PLAYER_LOOKING_FOR_TEAM";

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "city", nullable = false, length = 100)
    @Builder.Default
    private String city = "Surat";

    @Column(name = "state", length = 100)
    @Builder.Default
    private String state = "Gujarat";

    @Column(name = "format", length = 20)
    @Builder.Default
    private String format = "T20";

    @Column(name = "player_role", length = 50)
    private String playerRole;

    @Column(name = "availability", length = 100)
    private String availability;

    @Column(name = "contact_preference", length = 50)
    @Builder.Default
    private String contactPreference = "IN_APP";

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(name = "responses_count", nullable = false)
    @Builder.Default
    private Integer responsesCount = 0;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    @Column(name = "boosted_until")
    private LocalDate boostedUntil;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
