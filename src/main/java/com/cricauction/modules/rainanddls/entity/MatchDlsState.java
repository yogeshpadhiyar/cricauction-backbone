package com.cricauction.modules.rainanddls.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_dls_state",
        indexes = {
                @Index(name = "idx_match_dls_state_match", columnList = "match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchDlsState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @Column(name = "method", nullable = false, length = 50)
    @Builder.Default
    private String method = "DLS_V5_STANDARD";

    @Column(name = "interrupted_at_over")
    private Double interruptedAtOver;

    @Column(name = "wickets_lost_at_stoppage", nullable = false)
    @Builder.Default
    private Integer wicketsLostAtStoppage = 0;

    @Column(name = "original_overs", nullable = false)
    @Builder.Default
    private Integer originalOvers = 20;

    @Column(name = "revised_overs", nullable = false)
    @Builder.Default
    private Integer revisedOvers = 20;

    @Column(name = "team1_total_runs", nullable = false)
    @Builder.Default
    private Integer team1TotalRuns = 0;

    @Column(name = "team1_resources_used_percent", nullable = false)
    @Builder.Default
    private Double team1ResourcesUsedPercent = 100.0;

    @Column(name = "team2_resources_available_percent", nullable = false)
    @Builder.Default
    private Double team2ResourcesAvailablePercent = 100.0;

    @Column(name = "revised_target_runs", nullable = false)
    @Builder.Default
    private Integer revisedTargetRuns = 0;

    @Column(name = "overs_remaining", nullable = false)
    @Builder.Default
    private Double oversRemaining = 0.0;

    @Column(name = "par_score_at_restart", nullable = false)
    @Builder.Default
    private Integer parScoreAtRestart = 0;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
