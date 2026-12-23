package com.cricauction.modules.badges.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "badges",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_badge_id", columnNames = {"badge_id"})
        },
        indexes = {
                @Index(name = "idx_badges_category", columnList = "category")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "badge_id", nullable = false, unique = true, length = 50)
    private String badgeId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Column(name = "category", nullable = false, length = 30)
    private String category;

    @Column(name = "icon", nullable = false, length = 255)
    private String icon;

    @Column(name = "rarity", nullable = false, length = 20)
    @Builder.Default
    private String rarity = "COMMON";

    @Column(name = "earned_count", nullable = false)
    @Builder.Default
    private Integer earnedCount = 0;

    @Column(name = "criteria_json", columnDefinition = "TEXT")
    @Builder.Default
    private String criteriaJson = "{}";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
