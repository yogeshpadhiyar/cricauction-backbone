package com.cricauction.modules.officials.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.officials.entity.enums.GroundRating;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_reports",
        indexes = {
                @Index(name = "idx_match_reports_match", columnList = "match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by_user_id", nullable = false)
    private User submittedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "pitch_rating", nullable = false, length = 30)
    @Builder.Default
    private GroundRating pitchRating = GroundRating.GOOD;

    @Enumerated(EnumType.STRING)
    @Column(name = "outfield_rating", nullable = false, length = 30)
    @Builder.Default
    private GroundRating outfieldRating = GroundRating.GOOD;

    @Column(name = "fair_play_scores_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String fairPlayScoresJson = "[]";

    @Column(name = "disciplinary_incidents_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String disciplinaryIncidentsJson = "[]";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
