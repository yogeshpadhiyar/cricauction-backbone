package com.cricauction.modules.rainanddls.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_interruptions",
        indexes = {
                @Index(name = "idx_interruptions_match", columnList = "match_id, innings_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchInterruption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "innings_number", nullable = false)
    @Builder.Default
    private Integer inningsNumber = 1;

    @Column(name = "interrupted_at_over", nullable = false)
    private Double interruptedAtOver;

    @Column(name = "reason", nullable = false, length = 50)
    @Builder.Default
    private String reason = "RAIN";

    @Column(name = "interrupted_at", nullable = false)
    private Instant interruptedAt;

    @Column(name = "resumed_at")
    private Instant resumedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
