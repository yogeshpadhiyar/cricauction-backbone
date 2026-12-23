package com.cricauction.modules.scoring.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_player_stats",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_player_match_innings", columnNames = {"match_id", "innings_number", "player_id"})
        },
        indexes = {
                @Index(name = "idx_match_player_stats_match", columnList = "match_id, innings_number"),
                @Index(name = "idx_match_player_stats_player", columnList = "player_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchPlayerStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "innings_number", nullable = false)
    @Builder.Default
    private Integer inningsNumber = 1;

    @Column(name = "player_id", nullable = false, length = 50)
    private String playerId;

    @Column(name = "player_name", length = 100)
    private String playerName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    // Batting Statistics
    @Column(name = "batting_runs", nullable = false)
    @Builder.Default
    private Integer battingRuns = 0;

    @Column(name = "balls_faced", nullable = false)
    @Builder.Default
    private Integer ballsFaced = 0;

    @Column(name = "fours", nullable = false)
    @Builder.Default
    private Integer fours = 0;

    @Column(name = "sixes", nullable = false)
    @Builder.Default
    private Integer sixes = 0;

    @Column(name = "is_out", nullable = false)
    @Builder.Default
    private Boolean isOut = false;

    @Column(name = "dismissal_summary", length = 255)
    private String dismissalSummary;

    // Bowling Statistics
    @Column(name = "overs_bowled", nullable = false)
    @Builder.Default
    private Integer oversBowled = 0;

    @Column(name = "balls_bowled_in_current_over", nullable = false)
    @Builder.Default
    private Integer ballsBowledInCurrentOver = 0;

    @Column(name = "maiden_overs", nullable = false)
    @Builder.Default
    private Integer maidenOvers = 0;

    @Column(name = "runs_conceded", nullable = false)
    @Builder.Default
    private Integer runsConceded = 0;

    @Column(name = "wickets_taken", nullable = false)
    @Builder.Default
    private Integer wicketsTaken = 0;

    @Column(name = "dots_bowled", nullable = false)
    @Builder.Default
    private Integer dotsBowled = 0;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
