package com.cricauction.modules.matchsetup.entity;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.matchsetup.entity.enums.SubstitutionReason;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_substitutions",
        indexes = {
                @Index(name = "idx_match_subs_match_team", columnList = "match_id, team_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchSubstitution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "outgoing_player_id", nullable = false, length = 50)
    private String outgoingPlayerId;

    @Column(name = "incoming_player_id", nullable = false, length = 50)
    private String incomingPlayerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 50)
    private SubstitutionReason reason;

    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
