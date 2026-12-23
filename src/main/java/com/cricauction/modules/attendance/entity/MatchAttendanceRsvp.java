package com.cricauction.modules.attendance.entity;

import com.cricauction.modules.attendance.entity.enums.RsvpStatus;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_attendance_rsvps",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_poll_player_rsvp", columnNames = {"poll_id", "player_id"})
        },
        indexes = {
                @Index(name = "idx_attendance_rsvps_poll", columnList = "poll_id, status"),
                @Index(name = "idx_attendance_rsvps_team", columnList = "team_id, match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchAttendanceRsvp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "poll_id", nullable = false)
    private MatchAttendancePoll poll;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "player_id", nullable = false, length = 50)
    private String playerId;

    @Column(name = "player_name", length = 100)
    private String playerName;

    @Column(name = "role", length = 50)
    @Builder.Default
    private String role = "Player";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private RsvpStatus status = RsvpStatus.PENDING;

    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "is_captain_override", nullable = false)
    @Builder.Default
    private Boolean isCaptainOverride = false;

    @Column(name = "override_reason", length = 255)
    private String overrideReason;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
