package com.cricauction.modules.milestones.entity;

import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_awards",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_awards", columnNames = {"tournament_id"})
        },
        indexes = {
                @Index(name = "idx_tournament_awards_tourn", columnList = "tournament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentAward {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false, unique = true)
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "champion_team_id")
    private Team championTeam;

    @Column(name = "champion_team_name", length = 150)
    private String championTeamName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "runner_up_team_id")
    private Team runnerUpTeam;

    @Column(name = "runner_up_team_name", length = 150)
    private String runnerUpTeamName;

    @Column(name = "player_of_tournament_name", length = 100)
    private String playerOfTournamentName;

    @Column(name = "player_of_tournament_mvp_points")
    private Double playerOfTournamentMvpPoints;

    @Column(name = "orange_cap_player_name", length = 100)
    private String orangeCapPlayerName;

    @Column(name = "orange_cap_runs")
    private Integer orangeCapRuns;

    @Column(name = "purple_cap_player_name", length = 100)
    private String purpleCapPlayerName;

    @Column(name = "purple_cap_wickets")
    private Integer purpleCapWickets;

    @Column(name = "max_sixes_player_name", length = 100)
    private String maxSixesPlayerName;

    @Column(name = "max_sixes_count")
    private Integer maxSixesCount;

    @Column(name = "fair_play_team_name", length = 150)
    private String fairPlayTeamName;

    @Column(name = "fair_play_score")
    private Double fairPlayScore;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
