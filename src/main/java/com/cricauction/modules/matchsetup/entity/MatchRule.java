package com.cricauction.modules.matchsetup.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "match_rules", indexes = {
        @Index(name = "idx_match_rules_match", columnList = "match_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @Column(name = "total_overs", nullable = false)
    @Builder.Default
    private Integer totalOvers = 20;

    @Column(name = "max_overs_per_bowler", nullable = false)
    @Builder.Default
    private Integer maxOversPerBowler = 4;

    @Column(name = "ball_type", nullable = false, length = 30)
    @Builder.Default
    private String ballType = "LEATHER";

    @Column(name = "powerplay_overs_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String powerplayOversJson = "[]";

    @Column(name = "wide_penalty_runs", nullable = false)
    @Builder.Default
    private Integer widePenaltyRuns = 1;

    @Column(name = "no_ball_penalty_runs", nullable = false)
    @Builder.Default
    private Integer noBallPenaltyRuns = 1;

    @Column(name = "free_hit_enabled", nullable = false)
    @Builder.Default
    private Boolean freeHitEnabled = true;

    @Column(name = "dls_applicable", nullable = false)
    @Builder.Default
    private Boolean dlsApplicable = false;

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
