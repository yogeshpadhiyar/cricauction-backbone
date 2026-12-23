package com.cricauction.modules.highlights.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "player_match_share_cards", indexes = {
        @Index(name = "idx_player_match_share_cards_user", columnList = "user_id"),
        @Index(name = "idx_player_match_share_cards_match", columnList = "match_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_player_match_share_card", columnNames = {"user_id", "match_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMatchShareCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "share_card_url", nullable = false, length = 500)
    private String shareCardUrl;

    @Column(name = "deep_link", nullable = false, length = 500)
    private String deepLink;

    @Column
    private Integer runs;

    @Column
    private Integer balls;

    @Column
    private Integer wickets;

    @Column(precision = 4, scale = 1)
    private BigDecimal overs;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
