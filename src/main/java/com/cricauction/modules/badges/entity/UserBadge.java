package com.cricauction.modules.badges.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "user_badges",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_user_badge", columnNames = {"user_id", "badge_id"})
        },
        indexes = {
                @Index(name = "idx_user_badges_user", columnList = "user_id"),
                @Index(name = "idx_user_badges_badge", columnList = "badge_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBadge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "badge_id", referencedColumnName = "badge_id", nullable = false)
    private Badge badge;

    @Column(name = "trigger_context", length = 255)
    private String triggerContext;

    @Column(name = "is_showcased", nullable = false)
    @Builder.Default
    private Boolean isShowcased = false;

    @CreationTimestamp
    @Column(name = "earned_at", nullable = false, updatable = false)
    private Instant earnedAt;
}
