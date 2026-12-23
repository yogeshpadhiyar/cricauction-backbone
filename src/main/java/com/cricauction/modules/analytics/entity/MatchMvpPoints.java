package com.cricauction.modules.analytics.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_mvp_points",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_match_mvp_player", columnNames = {"match_id", "player_id"})
        },
        indexes = {
                @Index(name = "idx_match_mvp_match_rank", columnList = "match_id, rank"),
                @Index(name = "idx_match_mvp_player", columnList = "player_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchMvpPoints {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "player_id", nullable = false, length = 50)
    private String playerId;

    @Column(name = "player_name", length = 100)
    private String playerName;

    @Column(name = "batting_points", nullable = false)
    @Builder.Default
    private Double battingPoints = 0.0;

    @Column(name = "bowling_points", nullable = false)
    @Builder.Default
    private Double bowlingPoints = 0.0;

    @Column(name = "fielding_points", nullable = false)
    @Builder.Default
    private Double fieldingPoints = 0.0;

    @Column(name = "total_points", nullable = false)
    @Builder.Default
    private Double totalPoints = 0.0;

    @Column(name = "rank", nullable = false)
    @Builder.Default
    private Integer rank = 1;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
