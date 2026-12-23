package com.cricauction.modules.matchsetup.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.matchsetup.entity.enums.TossCall;
import com.cricauction.modules.matchsetup.entity.enums.TossDecision;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "match_toss", indexes = {
        @Index(name = "idx_match_toss_match", columnList = "match_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchToss {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calling_team_id")
    private Team callingTeam;

    @Enumerated(EnumType.STRING)
    @Column(name = "toss_call", length = 10)
    private TossCall tossCall;

    @Enumerated(EnumType.STRING)
    @Column(name = "toss_outcome", length = 10)
    private TossCall tossOutcome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_team_id")
    private Team winnerTeam;

    @Enumerated(EnumType.STRING)
    @Column(name = "elected_to", length = 10)
    private TossDecision electedTo;

    @Column(name = "pitch_condition", length = 50)
    private String pitchCondition;

    @Column(name = "weather_condition", length = 50)
    private String weatherCondition;

    @Column(name = "ground_condition", length = 50)
    private String groundCondition;

    @Column(name = "toss_summary", length = 255)
    private String tossSummary;

    @Column(name = "flipped_at")
    private Instant flippedAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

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
