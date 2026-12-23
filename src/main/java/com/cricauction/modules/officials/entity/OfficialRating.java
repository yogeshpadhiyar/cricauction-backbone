package com.cricauction.modules.officials.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "official_ratings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_match_official_rater", columnNames = {"match_id", "official_user_id", "rated_by_user_id"})
        },
        indexes = {
                @Index(name = "idx_official_ratings_official", columnList = "official_user_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfficialRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "official_user_id", nullable = false)
    private User officialUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rated_by_user_id", nullable = false)
    private User ratedBy;

    @Column(name = "rating", nullable = false)
    private Integer rating;

    @Column(name = "feedback", length = 500)
    private String feedback;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
