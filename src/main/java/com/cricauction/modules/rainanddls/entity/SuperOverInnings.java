package com.cricauction.modules.rainanddls.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "super_over_innings",
        indexes = {
                @Index(name = "idx_super_over_match", columnList = "match_id, super_over_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SuperOverInnings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "super_over_number", nullable = false)
    @Builder.Default
    private Integer superOverNumber = 1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batting_first_team_id", nullable = false)
    private Team battingFirstTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bowling_first_team_id", nullable = false)
    private Team bowlingFirstTeam;

    @Column(name = "current_innings", nullable = false)
    @Builder.Default
    private Integer currentInnings = 1;

    @Column(name = "team1_runs", nullable = false)
    @Builder.Default
    private Integer team1Runs = 0;

    @Column(name = "team1_wickets", nullable = false)
    @Builder.Default
    private Integer team1Wickets = 0;

    @Column(name = "team1_balls", nullable = false)
    @Builder.Default
    private Integer team1Balls = 0;

    @Column(name = "team2_runs", nullable = false)
    @Builder.Default
    private Integer team2Runs = 0;

    @Column(name = "team2_wickets", nullable = false)
    @Builder.Default
    private Integer team2Wickets = 0;

    @Column(name = "team2_balls", nullable = false)
    @Builder.Default
    private Integer team2Balls = 0;

    @Column(name = "target_for_team2")
    private Integer targetForTeam2;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_team_id")
    private Team winnerTeam;

    @Column(name = "result_description", length = 255)
    private String resultDescription;

    @Column(name = "is_completed", nullable = false)
    @Builder.Default
    private Boolean isCompleted = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
