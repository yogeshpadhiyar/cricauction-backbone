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
        name = "player_bowling_stats",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_player_bowling_stat", columnNames = {"user_id", "format", "period"})
        },
        indexes = {
                @Index(name = "idx_bowling_stats_user", columnList = "user_id, format")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerBowlingStat {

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

    @Column(name = "overs", nullable = false, precision = 6, scale = 1)
    @Builder.Default
    private BigDecimal overs = BigDecimal.ZERO;

    @Column(name = "maidens", nullable = false)
    @Builder.Default
    private Integer maidens = 0;

    @Column(name = "runs", nullable = false)
    @Builder.Default
    private Integer runs = 0;

    @Column(name = "wickets", nullable = false)
    @Builder.Default
    private Integer wickets = 0;

    @Column(name = "best_innings", length = 20)
    @Builder.Default
    private String bestInnings = "0/0";

    @Column(name = "average", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal average = BigDecimal.ZERO;

    @Column(name = "economy", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal economy = BigDecimal.ZERO;

    @Column(name = "strike_rate", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal strikeRate = BigDecimal.ZERO;

    @Column(name = "four_wicket_hauls", nullable = false)
    @Builder.Default
    private Integer fourWicketHauls = 0;

    @Column(name = "five_wicket_hauls", nullable = false)
    @Builder.Default
    private Integer fiveWicketHauls = 0;

    @Column(name = "wides_bowled", nullable = false)
    @Builder.Default
    private Integer widesBowled = 0;

    @Column(name = "noballs", nullable = false)
    @Builder.Default
    private Integer noballs = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
