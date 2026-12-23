package com.cricauction.modules.sponsor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "sponsor_impressions",
        indexes = {
                @Index(name = "idx_sponsor_impressions_sponsor", columnList = "sponsor_id, event_type")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SponsorImpression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sponsor_id", nullable = false)
    private TournamentSponsor sponsor;

    @Column(name = "event_type", nullable = false, length = 20)
    @Builder.Default
    private String eventType = "IMPRESSION";

    @Column(name = "placement", nullable = false, length = 50)
    @Builder.Default
    private String placement = "SCORECARD_HEADER";

    @Column(name = "match_id", length = 50)
    private String matchId;

    @Column(name = "user_id")
    private Long userId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
