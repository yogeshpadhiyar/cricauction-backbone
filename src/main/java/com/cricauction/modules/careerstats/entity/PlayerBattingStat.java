package com.cricauction.modules.careerstats.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "player_batting_stats",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_player_batting_stat", columnNames = {"user_id", "format", "period"})
        },
        indexes = {
                @Index(name = "idx_batting_stats_user", columnList = "user_id, format")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerBattingStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "format", nullable = false, length = 20)
    @Builder.Default
    private String format = "T20";

    @Column(name = "period", nullable = false, length = 20)
    @Builder.Default
    private String period = "ALL";

    @Column(name = "matches", nullable = false)
    @Builder.Default
    private Integer matches = 0;

    @Column(name = "innings", nullable = false)
    @Builder.Default
    private Integer innings = 0;

    @Column(name = "not_outs", nullable = false)
    @Builder.Default
    private Integer notOuts = 0;

    @Column(name = "runs", nullable = false)
    @Builder.Default
    private Integer runs = 0;

    @Column(name = "highest_score", nullable = false)
    @Builder.Default
    private Integer highestScore = 0;

    @Column(name = "average", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal average = BigDecimal.ZERO;

    @Column(name = "strike_rate", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal strikeRate = BigDecimal.ZERO;

    @Column(name = "hundreds", nullable = false)
    @Builder.Default
    private Integer hundreds = 0;

    @Column(name = "fifties", nullable = false)
    @Builder.Default
    private Integer fifties = 0;

    @Column(name = "thirties", nullable = false)
    @Builder.Default
    private Integer thirties = 0;

    @Column(name = "fours", nullable = false)
    @Builder.Default
    private Integer fours = 0;

    @Column(name = "sixes", nullable = false)
    @Builder.Default
    private Integer sixes = 0;

    @Column(name = "ducks", nullable = false)
    @Builder.Default
    private Integer ducks = 0;

    @Column(name = "dismissal_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String dismissalJson = "{}";

    @Column(name = "form_last5_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String formLast5Json = "[]";

    @Column(name = "mvp_points", nullable = false)
    @Builder.Default
    private Integer mvpPoints = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
