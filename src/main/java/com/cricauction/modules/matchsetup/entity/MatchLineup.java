package com.cricauction.modules.matchsetup.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_lineups",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_match_team_lineup", columnNames = {"match_id", "team_id"})
        },
        indexes = {
                @Index(name = "idx_match_lineups_match_team", columnList = "match_id, team_id"),
                @Index(name = "idx_match_lineups_team", columnList = "team_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchLineup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "captain_player_id", nullable = false, length = 50)
    private String captainPlayerId;

    @Column(name = "vice_captain_player_id", length = 50)
    private String viceCaptainPlayerId;

    @Column(name = "wicket_keeper_player_id", length = 50)
    private String wicketKeeperPlayerId;

    @Column(name = "playing_xi_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String playingXiJson = "[]";

    @Column(name = "substitutes_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String substitutesJson = "[]";

    @Column(name = "impact_nominees_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String impactNomineesJson = "[]";

    @Column(name = "is_locked", nullable = false)
    @Builder.Default
    private Boolean isLocked = true;

    @Column(name = "locked_at")
    private Instant lockedAt;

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
