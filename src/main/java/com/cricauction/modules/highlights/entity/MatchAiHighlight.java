package com.cricauction.modules.highlights.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.tournament.entity.Tournament;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "match_ai_highlights", indexes = {
        @Index(name = "idx_match_ai_highlights_match", columnList = "match_id"),
        @Index(name = "idx_match_ai_highlights_tournament", columnList = "tournament_id"),
        @Index(name = "idx_match_ai_highlights_player", columnList = "player_user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchAiHighlight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id")
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_user_id")
    private User playerUser;

    @Column(nullable = false, length = 50)
    private String type;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Column(name = "share_card_url", length = 500)
    private String shareCardUrl;

    @Column(name = "share_link", length = 500)
    private String shareLink;

    @Column(name = "video_clip_url", length = 500)
    private String videoClipUrl;

    @Column(nullable = false, length = 30)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
