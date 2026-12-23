package com.cricauction.modules.whitelabel.entity;

import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "broadcast_overlay_tokens",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_broadcast_match", columnNames = {"match_id"}),
                @UniqueConstraint(name = "uq_broadcast_token", columnNames = {"overlay_token"})
        },
        indexes = {
                @Index(name = "idx_broadcast_tokens_match", columnList = "match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BroadcastOverlayToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @Column(name = "overlay_token", nullable = false, length = 100)
    private String overlayToken;

    @Column(name = "last_triggered_graphic", length = 50)
    private String lastTriggeredGraphic;

    @Column(name = "sponsor_logo_url", length = 255)
    private String sponsorLogoUrl;

    @Column(name = "graphic_duration_seconds")
    @Builder.Default
    private Integer graphicDurationSeconds = 5;

    @Column(name = "triggered_at")
    private Instant triggeredAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
