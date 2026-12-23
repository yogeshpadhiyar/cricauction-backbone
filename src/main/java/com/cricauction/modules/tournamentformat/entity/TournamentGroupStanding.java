package com.cricauction.modules.tournamentformat.entity;

import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_group_standings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_group_team_standing", columnNames = {"tournament_id", "group_name", "team_id"})
        },
        indexes = {
                @Index(name = "idx_group_standings_rank", columnList = "tournament_id, group_name, rank")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentGroupStanding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "team_name", nullable = false, length = 150)
    private String teamName;

    @Column(name = "rank", nullable = false)
    @Builder.Default
    private Integer rank = 1;

    @Column(name = "played", nullable = false)
    @Builder.Default
    private Integer played = 0;

    @Column(name = "won", nullable = false)
    @Builder.Default
    private Integer won = 0;

    @Column(name = "lost", nullable = false)
    @Builder.Default
    private Integer lost = 0;

    @Column(name = "tied", nullable = false)
    @Builder.Default
    private Integer tied = 0;

    @Column(name = "nr", nullable = false)
    @Builder.Default
    private Integer nr = 0;

    @Column(name = "points", nullable = false)
    @Builder.Default
    private Integer points = 0;

    @Column(name = "for_runs", nullable = false)
    @Builder.Default
    private Integer forRuns = 0;

    @Column(name = "for_balls", nullable = false)
    @Builder.Default
    private Integer forBalls = 0;

    @Column(name = "against_runs", nullable = false)
    @Builder.Default
    private Integer againstRuns = 0;

    @Column(name = "against_balls", nullable = false)
    @Builder.Default
    private Integer againstBalls = 0;

    @Column(name = "nrr", nullable = false)
    @Builder.Default
    private Double nrr = 0.0;

    @Column(name = "qualification_status", nullable = false, length = 50)
    @Builder.Default
    private String qualificationStatus = "IN_CONTENTION";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
