package com.cricauction.modules.milestones.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_milestones",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_milestones", columnNames = {"tournament_id"})
        },
        indexes = {
                @Index(name = "idx_tournament_milestones_tourn", columnList = "tournament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentMilestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false, unique = true)
    private Tournament tournament;

    @Column(name = "total_matches_played", nullable = false)
    @Builder.Default
    private Integer totalMatchesPlayed = 0;

    @Column(name = "total_runs_scored", nullable = false)
    @Builder.Default
    private Integer totalRunsScored = 0;

    @Column(name = "total_fours", nullable = false)
    @Builder.Default
    private Integer totalFours = 0;

    @Column(name = "total_sixes", nullable = false)
    @Builder.Default
    private Integer totalSixes = 0;

    @Column(name = "centuries_count", nullable = false)
    @Builder.Default
    private Integer centuriesCount = 0;

    @Column(name = "fifties_count", nullable = false)
    @Builder.Default
    private Integer fiftiesCount = 0;

    @Column(name = "hat_tricks_count", nullable = false)
    @Builder.Default
    private Integer hatTricksCount = 0;

    @Column(name = "maidens_count", nullable = false)
    @Builder.Default
    private Integer maidensCount = 0;

    @Column(name = "highest_team_total_score")
    private Integer highestTeamTotalScore;

    @Column(name = "highest_team_total_name", length = 150)
    private String highestTeamTotalName;

    @Column(name = "lowest_team_total_score")
    private Integer lowestTeamTotalScore;

    @Column(name = "lowest_team_total_name", length = 150)
    private String lowestTeamTotalName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
