package com.cricauction.modules.tournamentformat.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_groups",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_group_name", columnNames = {"tournament_id", "group_name"})
        },
        indexes = {
                @Index(name = "idx_tournament_groups_tourn", columnList = "tournament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    @Column(name = "team_ids_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String teamIdsJson = "[]";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
