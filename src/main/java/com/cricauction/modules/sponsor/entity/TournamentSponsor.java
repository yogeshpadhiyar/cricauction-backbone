package com.cricauction.modules.sponsor.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "tournament_sponsors",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tournament_sponsor_public_id", columnNames = {"public_id"})
        },
        indexes = {
                @Index(name = "idx_tournament_sponsors_tourn", columnList = "tournament_id, is_active")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentSponsor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "brand_name", nullable = false, length = 150)
    private String brandName;

    @Column(name = "tier", nullable = false, length = 50)
    @Builder.Default
    private String tier = "TITLE_SPONSOR";

    @Column(name = "website_url", length = 255)
    private String websiteUrl;

    @Column(name = "placement_slots_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String placementSlotsJson = "[]";

    @Column(name = "logo_url", length = 255)
    private String logoUrl;

    @Column(name = "banner_url", length = 255)
    private String bannerUrl;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "total_impressions", nullable = false)
    @Builder.Default
    private Long totalImpressions = 0L;

    @Column(name = "total_clicks", nullable = false)
    @Builder.Default
    private Long totalClicks = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
