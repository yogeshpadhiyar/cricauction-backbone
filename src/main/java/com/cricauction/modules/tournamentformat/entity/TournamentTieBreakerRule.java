package com.cricauction.modules.tournamentformat.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_tie_breaker_rules",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_tie_breaker", columnNames = {"tournament_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentTieBreakerRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false, unique = true)
    private Tournament tournament;

    @Column(name = "priority_order_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String priorityOrderJson = "[\"POINTS\",\"MOST_WINS\",\"HEAD_TO_HEAD\",\"NET_RUN_RATE\",\"FAIR_PLAY_POINTS\"]";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
