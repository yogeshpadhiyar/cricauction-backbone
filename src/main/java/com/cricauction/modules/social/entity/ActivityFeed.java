package com.cricauction.modules.social.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "activity_feed",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_activity_feed_public_id", columnNames = {"public_id"})
        },
        indexes = {
                @Index(name = "idx_activity_feed_user", columnList = "user_id"),
                @Index(name = "idx_activity_feed_type", columnList = "activity_type"),
                @Index(name = "idx_activity_feed_created", columnList = "created_at DESC")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityFeed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "activity_type", nullable = false, length = 50)
    @Builder.Default
    private String activityType = "MATCH_PERFORMANCE";

    @Column(name = "content_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String contentJson = "{}";

    @Column(name = "cheers_count", nullable = false)
    @Builder.Default
    private Integer cheersCount = 0;

    @Column(name = "comments_count", nullable = false)
    @Builder.Default
    private Integer commentsCount = 0;

    @Column(name = "is_public", nullable = false)
    @Builder.Default
    private Boolean isPublic = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
