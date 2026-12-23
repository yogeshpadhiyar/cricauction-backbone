package com.cricauction.modules.leaderboard.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "leaderboard_snapshots",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_leaderboard_snapshot", columnNames = {"snapshot_type", "scope", "scope_value", "period", "format"})
        },
        indexes = {
                @Index(name = "idx_leaderboard_lookup", columnList = "snapshot_type, scope, scope_value")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaderboardSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "snapshot_type", nullable = false, length = 50)
    private String snapshotType;

    @Column(name = "scope", nullable = false, length = 20)
    @Builder.Default
    private String scope = "CITY";

    @Column(name = "scope_value", nullable = false, length = 100)
    @Builder.Default
    private String scopeValue = "Surat";

    @Column(name = "period", nullable = false, length = 20)
    @Builder.Default
    private String period = "THISMONTH";

    @Column(name = "format", nullable = false, length = 20)
    @Builder.Default
    private String format = "T20";

    @Column(name = "data_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String dataJson = "[]";

    @Column(name = "total_count", nullable = false)
    @Builder.Default
    private Integer totalCount = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
