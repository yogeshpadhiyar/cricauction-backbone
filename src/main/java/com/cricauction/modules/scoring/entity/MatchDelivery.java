package com.cricauction.modules.scoring.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.scoring.entity.enums.BoundaryType;
import com.cricauction.modules.scoring.entity.enums.DismissalType;
import com.cricauction.modules.scoring.entity.enums.DismissedRole;
import com.cricauction.modules.scoring.entity.enums.ExtraType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_deliveries",
        indexes = {
                @Index(name = "idx_match_deliveries_match_innings", columnList = "match_id, innings_number, id DESC"),
                @Index(name = "idx_match_deliveries_over", columnList = "match_id, innings_number, over_number"),
                @Index(name = "idx_match_deliveries_striker", columnList = "striker_id"),
                @Index(name = "idx_match_deliveries_bowler", columnList = "bowler_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "innings_number", nullable = false)
    @Builder.Default
    private Integer inningsNumber = 1;

    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @Column(name = "ball_number_in_over", nullable = false)
    private Integer ballNumberInOver;

    @Column(name = "legal_ball_number", nullable = false)
    @Builder.Default
    private Integer legalBallNumber = 0;

    @Column(name = "bowler_id", nullable = false, length = 50)
    private String bowlerId;

    @Column(name = "striker_id", nullable = false, length = 50)
    private String strikerId;

    @Column(name = "non_striker_id", nullable = false, length = 50)
    private String nonStrikerId;

    @Column(name = "runs_off_bat", nullable = false)
    @Builder.Default
    private Integer runsOffBat = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", length = 20)
    private ExtraType extraType;

    @Column(name = "extra_runs", nullable = false)
    @Builder.Default
    private Integer extraRuns = 0;

    @Column(name = "total_runs", nullable = false)
    @Builder.Default
    private Integer totalRuns = 0;

    @Column(name = "is_boundary", nullable = false)
    @Builder.Default
    private Boolean isBoundary = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "boundary_type", length = 10)
    private BoundaryType boundaryType;

    @Column(name = "is_wicket", nullable = false)
    @Builder.Default
    private Boolean isWicket = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "dismissal_type", length = 30)
    private DismissalType dismissalType;

    @Column(name = "dismissed_player_id", length = 50)
    private String dismissedPlayerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "dismissed_role", length = 20)
    private DismissedRole dismissedRole;

    @Column(name = "primary_fielder_id", length = 50)
    private String primaryFielderId;

    @Column(name = "secondary_fielder_id", length = 50)
    private String secondaryFielderId;

    @Column(name = "is_direct_hit")
    @Builder.Default
    private Boolean isDirectHit = false;

    @Column(name = "ball_speed_kmph")
    private Double ballSpeedKmph;

    @Column(name = "is_free_hit", nullable = false)
    @Builder.Default
    private Boolean isFreeHit = false;

    @Column(name = "is_undone", nullable = false)
    @Builder.Default
    private Boolean isUndone = false;

    @Column(name = "commentary_text", columnDefinition = "TEXT")
    private String commentaryText;

    @Column(name = "is_milestone", nullable = false)
    @Builder.Default
    private Boolean isMilestone = false;

    @OneToOne(mappedBy = "delivery", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private DeliveryCoordinates coordinates;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
