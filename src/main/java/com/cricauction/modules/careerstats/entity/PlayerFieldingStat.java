package com.cricauction.modules.careerstats.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "player_fielding_stats",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_player_fielding_stat", columnNames = {"user_id"})
        },
        indexes = {
                @Index(name = "idx_fielding_stats_user", columnList = "user_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerFieldingStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "catches", nullable = false)
    @Builder.Default
    private Integer catches = 0;

    @Column(name = "run_outs", nullable = false)
    @Builder.Default
    private Integer runOuts = 0;

    @Column(name = "stumpings", nullable = false)
    @Builder.Default
    private Integer stumpings = 0;

    @Column(name = "direct_hits", nullable = false)
    @Builder.Default
    private Integer directHits = 0;

    @Column(name = "dropped_catches", nullable = false)
    @Builder.Default
    private Integer droppedCatches = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
