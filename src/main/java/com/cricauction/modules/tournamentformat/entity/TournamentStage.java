package com.cricauction.modules.tournamentformat.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_stages",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_stage", columnNames = {"tournament_id"})
        },
        indexes = {
                @Index(name = "idx_tournament_stages_tournament", columnList = "tournament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false, unique = true)
    private Tournament tournament;

    @Column(name = "format", nullable = false, length = 50)
    @Builder.Default
    private String format = "GROUPS_AND_IPL_PLAYOFFS";

    @Column(name = "groups_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String groupsJson = "[]";

    @Column(name = "progression_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String progressionJson = "{}";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
