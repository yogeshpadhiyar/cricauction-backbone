package com.cricauction.modules.scoring.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_partnerships",
        indexes = {
                @Index(name = "idx_match_partnerships_active", columnList = "match_id, innings_number, is_active")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchPartnership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "innings_number", nullable = false)
    @Builder.Default
    private Integer inningsNumber = 1;

    @Column(name = "wicket_number", nullable = false)
    private Integer wicketNumber;

    @Column(name = "batsman1_id", nullable = false, length = 50)
    private String batsman1Id;

    @Column(name = "batsman2_id", nullable = false, length = 50)
    private String batsman2Id;

    @Column(name = "runs", nullable = false)
    @Builder.Default
    private Integer runs = 0;

    @Column(name = "balls", nullable = false)
    @Builder.Default
    private Integer balls = 0;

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
