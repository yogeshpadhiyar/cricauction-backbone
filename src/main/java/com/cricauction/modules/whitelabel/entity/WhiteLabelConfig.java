package com.cricauction.modules.whitelabel.entity;

import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "white_label_configs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_white_label_tournament", columnNames = {"tournament_id"})
        },
        indexes = {
                @Index(name = "idx_white_label_tourn", columnList = "tournament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WhiteLabelConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false, unique = true)
    private Tournament tournament;

    @Column(name = "app_name", nullable = false, length = 150)
    private String appName;

    @Column(name = "primary_color_hex", nullable = false, length = 20)
    @Builder.Default
    private String primaryColorHex = "#1E3A8A";

    @Column(name = "accent_color_hex", nullable = false, length = 20)
    @Builder.Default
    private String accentColorHex = "#F59E0B";

    @Column(name = "custom_domain", length = 150)
    private String customDomain;

    @Column(name = "portal_url", length = 255)
    private String portalUrl;

    @Column(name = "exclusive_sponsor_only", nullable = false)
    @Builder.Default
    private Boolean exclusiveSponsorOnly = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
