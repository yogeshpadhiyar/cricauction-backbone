package com.cricauction.modules.attendance.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_attendance_polls",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_team_match_poll", columnNames = {"team_id", "match_id"})
        },
        indexes = {
                @Index(name = "idx_attendance_polls_team", columnList = "team_id"),
                @Index(name = "idx_attendance_polls_match", columnList = "match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchAttendancePoll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    @Column(name = "rsvp_deadline", nullable = false)
    private Instant rsvpDeadline;

    @Column(name = "match_call_time", nullable = false, length = 20)
    @Builder.Default
    private String matchCallTime = "14:15";

    @Column(name = "ground_location", length = 150)
    private String groundLocation;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
