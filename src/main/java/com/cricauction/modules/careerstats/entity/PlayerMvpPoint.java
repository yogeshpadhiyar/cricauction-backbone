package com.cricauction.modules.careerstats.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "player_mvp_points",
        indexes = {
                @Index(name = "idx_mvp_points_user", columnList = "user_id"),
                @Index(name = "idx_mvp_points_total", columnList = "total_points DESC")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMvpPoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "match_id", length = 50)
    private String matchId;

    @Column(name = "tournament_id", length = 50)
    private String tournamentId;

    @Column(name = "batting_points", nullable = false)
    @Builder.Default
    private Integer battingPoints = 0;

    @Column(name = "bowling_points", nullable = false)
    @Builder.Default
    private Integer bowlingPoints = 0;

    @Column(name = "fielding_points", nullable = false)
    @Builder.Default
    private Integer fieldingPoints = 0;

    @Column(name = "total_points", nullable = false)
    @Builder.Default
    private Integer totalPoints = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
